package tn.esprit.mlclustering.service;

import org.springframework.stereotype.Service;
import tn.esprit.mlclustering.dto.RunRequest;
import tn.esprit.mlclustering.entity.AlgorithmType;
import tn.esprit.mlclustering.entity.ClusterAssignment;
import tn.esprit.mlclustering.entity.ClusteringRun;
import tn.esprit.mlclustering.entity.RunStatus;
import tn.esprit.mlclustering.exception.BadRequestException;
import tn.esprit.mlclustering.exception.ConflictException;
import tn.esprit.mlclustering.exception.ResourceNotFoundException;
import tn.esprit.mlclustering.repository.ClusterAssignmentRepository;
import tn.esprit.mlclustering.repository.ClusteringRunRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RunService {

    static final Set<String> CRITERIA = Set.of("academicLevel", "skills", "learningStyle", "weeklyHours", "interests");

    private final ClusteringRunRepository runs;
    private final ClusterAssignmentRepository assignments;
    private final RunExecutor executor;

    public RunService(ClusteringRunRepository runs, ClusterAssignmentRepository assignments, RunExecutor executor) {
        this.runs = runs;
        this.assignments = assignments;
        this.executor = executor;
    }

    /** Saves the request and answers at once. The calculation goes on in the background. */
    public ClusteringRun create(RunRequest request, String token) {
        check(request);
        AlgorithmType algorithm = request.algorithm() == null ? AlgorithmType.KMEANS : request.algorithm();
        ClusteringRun run = runs.save(new ClusteringRun(request.courseId(), algorithm, request.k(),
                request.groupCount(), request.criteria()));
        executor.execute(run.getId(), request.studentIds(), token);
        return run;
    }

    public List<ClusteringRun> findAll() {
        return runs.findAllByOrderByIdDesc();
    }

    public ClusteringRun findById(String id) {
        return runs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Run " + id + " not found"));
    }

    /** For the clusters, the groups and the quality: they exist only when the run is DONE. */
    public ClusteringRun findDone(String id) {
        ClusteringRun run = findById(id);
        if (run.getStatus() != RunStatus.DONE) {
            throw new ConflictException("Run " + id + " has no result: its status is " + run.getStatus());
        }
        return run;
    }

    public List<ClusterAssignment> findAssignments(String id) {
        findDone(id);
        return assignments.findByRunIdOrderByGroupIndexAscUserIdAsc(id);
    }

    public void delete(String id) {
        if (!findById(id).getStatus().isFinished()) {
            throw new ConflictException("Run " + id + " is not finished yet");
        }
        assignments.deleteByRunId(id);
        runs.deleteById(id);
    }

    private static void check(RunRequest request) {
        int students = request.studentIds().size();
        if (new HashSet<>(request.studentIds()).size() != students) {
            throw new BadRequestException("A student is in studentIds twice");
        }
        if (students < 3) {
            throw new BadRequestException("At least 3 students are needed");
        }
        if (request.groupCount() > students) {
            throw new BadRequestException("groupCount is greater than the number of students");
        }
        if (request.k() != null && request.k() >= students) {
            throw new BadRequestException("k must be lower than the number of students");
        }
        if (!CRITERIA.containsAll(request.criteria().keySet())) {
            throw new BadRequestException("Unknown criterion. Possible criteria: " + CRITERIA.stream().sorted().toList());
        }
        double total = request.criteria().values().stream().mapToDouble(Double::doubleValue).sum();
        if (Math.abs(total - 1) > 0.001) {
            throw new BadRequestException("The total of the criteria must be 1");
        }
    }
}
