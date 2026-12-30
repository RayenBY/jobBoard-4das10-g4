package tn.university.ms3.service;

import feign.FeignException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms4ClusteringClient;
import tn.university.ms3.dto.GroupGenerationAssignmentsResponse;
import tn.university.ms3.dto.GroupGenerationRequestBody;
import tn.university.ms3.dto.GroupGenerationRequestResponse;
import tn.university.ms3.dto.GroupGenerationStatusResponse;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.entity.GroupGenerationRequest;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.GroupGenerationRequestRepository;
import tn.university.ms3.security.CurrentUser;

@Service
public class GroupGenerationService {

    private static final Set<String> CRITERIA = Set.of(
            "academicLevel", "skills", "learningStyle", "weeklyHours", "interests");

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final GroupGenerationRequestRepository requestRepository;
    private final Ms4ClusteringClient ms4Client;
    private final GeneratedGroupService generatedGroupService;

    public GroupGenerationService(CourseRepository courseRepository,
                                  EnrollmentRepository enrollmentRepository,
                                  GroupGenerationRequestRepository requestRepository,
                                  Ms4ClusteringClient ms4Client,
                                  GeneratedGroupService generatedGroupService) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.requestRepository = requestRepository;
        this.ms4Client = ms4Client;
        this.generatedGroupService = generatedGroupService;
    }

    public GroupGenerationRequestResponse create(Long courseId, GroupGenerationRequestBody request, String requester) {
        requireRequester(requester);
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        CurrentUser.requireCourseOwner(course);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Generation request body is required");
        }

        List<Long> studentIds = activeStudentIds(courseId);
        validateRequest(request, studentIds.size());

        Ms4ClusteringClient.RunRequest remoteRequest = new Ms4ClusteringClient.RunRequest(
                courseId, studentIds, request.groupCount(), request.criteria(), request.k(),
                request.algorithm() == null ? null : request.algorithm().name());
        Ms4ClusteringClient.RunCreatedResponse remoteResponse;
        try {
            remoteResponse = ms4Client.createRun(remoteRequest);
        } catch (FeignException exception) {
            throw mapRemoteFailure(exception, RemoteOperation.CREATE);
        }

        if (remoteResponse == null || remoteResponse.runId() == null || remoteResponse.runId().isBlank()
                || !"PENDING".equals(remoteResponse.status())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "MS4 returned an invalid generation response");
        }

        GroupGenerationRequest saved = new GroupGenerationRequest();
        saved.setCourse(course);
        saved.setRunId(remoteResponse.runId());
        saved.setRequestedBy(requester);
        GroupGenerationRequest persisted;
        try {
            persisted = requestRepository.saveAndFlush(saved);
        } catch (DataAccessException exception) {
            // MS4 has already accepted the asynchronous run. A local persistence failure
            // means MS3 cannot safely return a trackable request to its caller.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "MS4 accepted the run, but MS3 could not persist its tracking record", exception);
        }

        return new GroupGenerationRequestResponse(
                persisted.getId(), courseId, remoteResponse.runId(), remoteResponse.status());
    }

    public GroupGenerationStatusResponse getStatus(Long requestId, String requester) {
        GroupGenerationRequest local = findOwnedRequest(requestId, requester);
        Ms4ClusteringClient.RunStatusResponse run;
        try {
            run = ms4Client.getRun(local.getRunId());
        } catch (FeignException exception) {
            throw mapRemoteFailure(exception, RemoteOperation.STATUS);
        }
        if (run == null || !local.getRunId().equals(run.runId())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "MS4 returned an invalid status response");
        }
        return new GroupGenerationStatusResponse(
                local.getId(), local.getCourse().getId(), run.runId(), run.status(), run.algorithm(), run.k(),
                run.groupCount(), run.criteria(), run.features(), run.silhouetteScore(), run.errorMessage(),
                run.startedAt(), run.finishedAt());
    }

    public GroupGenerationAssignmentsResponse getAssignments(Long requestId, String requester) {
        GroupGenerationRequest local = findOwnedRequest(requestId, requester);
        Ms4ClusteringClient.AssignmentsResponse assignments = fetchAssignments(local);
        List<GroupGenerationAssignmentsResponse.Assignment> result = assignments.assignments() == null
                ? List.of()
                : assignments.assignments().stream()
                        .map(a -> new GroupGenerationAssignmentsResponse.Assignment(
                                a.userId(), a.clusterIndex(), a.groupIndex(), a.distance()))
                        .toList();
        return new GroupGenerationAssignmentsResponse(
                local.getId(), local.getCourse().getId(), assignments.runId(), assignments.status(), result);
    }

    /** The tutor accepts the proposal of MS4: it becomes real study groups. */
    public List<StudyGroup> createGroups(Long requestId, String requester) {
        GroupGenerationRequest local = findOwnedRequest(requestId, requester);
        Ms4ClusteringClient.AssignmentsResponse assignments = fetchAssignments(local);
        if (assignments.assignments() == null || assignments.assignments().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "MS4 returned an invalid assignments response");
        }
        return generatedGroupService.save(local.getCourse().getId(), assignments.assignments());
    }

    private Ms4ClusteringClient.AssignmentsResponse fetchAssignments(GroupGenerationRequest local) {
        Ms4ClusteringClient.AssignmentsResponse assignments;
        try {
            assignments = ms4Client.getAssignments(local.getRunId());
        } catch (FeignException exception) {
            throw mapRemoteFailure(exception, RemoteOperation.ASSIGNMENTS);
        }
        if (assignments == null || !local.getRunId().equals(assignments.runId())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "MS4 returned an invalid assignments response");
        }
        return assignments;
    }

    private List<Long> activeStudentIds(Long courseId) {
        List<Enrollment> activeEnrollments = enrollmentRepository
                .findByCourseIdAndStatus(courseId, EnrollmentStatus.ACTIVE);
        List<Long> studentIds = activeEnrollments.stream().map(Enrollment::getStudentId).toList();
        if (studentIds.stream().anyMatch(id -> id == null || id <= 0)
                || studentIds.stream().distinct().count() != studentIds.size()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Course has an active enrollment with an invalid or duplicate student ID");
        }
        return studentIds;
    }

    private void validateRequest(GroupGenerationRequestBody request, int studentCount) {
        if (studentCount < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "At least three ACTIVE enrollments are required for MS4");
        }
        if (request.groupCount() > studentCount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "groupCount cannot exceed the number of ACTIVE enrollments");
        }
        if (request.k() != null && request.k() >= studentCount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "k must be lower than the number of ACTIVE enrollments");
        }
        Map<String, Double> criteria = request.criteria();
        if (criteria == null || !CRITERIA.containsAll(criteria.keySet())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown or missing clustering criteria");
        }
        double total = criteria.values().stream().mapToDouble(Double::doubleValue).sum();
        if (Math.abs(total - 1.0) > 0.001) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The sum of clustering criteria weights must be 1");
        }
    }

    private GroupGenerationRequest findOwnedRequest(Long requestId, String requester) {
        requireRequester(requester);
        return requestRepository.findByIdAndRequestedBy(requestId, requester)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Group generation request not found"));
    }

    private void requireRequester(String requester) {
        if (requester == null || requester.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A JWT subject is required");
        }
    }

    private ResponseStatusException mapRemoteFailure(FeignException exception, RemoteOperation operation) {
        int status = exception.status();
        if (status == HttpStatus.NOT_FOUND.value()
                && operation != RemoteOperation.CREATE) {
            return new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "The MS4 generation run was not found", exception);
        }
        if (status == HttpStatus.CONFLICT.value() && operation == RemoteOperation.ASSIGNMENTS) {
            return new ResponseStatusException(HttpStatus.CONFLICT,
                    "Assignments are not available until the MS4 run is DONE", exception);
        }
        if (status >= 400 && status < 500 && status != HttpStatus.NOT_FOUND.value()) {
            return new ResponseStatusException(HttpStatusCode.valueOf(status),
                    "MS4 rejected the group generation request with HTTP " + status, exception);
        }
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "MS4 is unavailable or did not accept the generation request", exception);
    }

    private enum RemoteOperation {
        CREATE,
        STATUS,
        ASSIGNMENTS
    }
}
