package tn.university.ms3.controller;

import java.util.List;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.service.CourseService;
import tn.university.ms3.service.EnrollmentService;
import tn.university.ms3.service.StudyGroupService;
import tn.university.ms3.dto.EnrollmentRequest;
import tn.university.ms3.dto.EnrollmentResponse;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin
@Tag(name = "Courses", description = "Manage courses and their groups and enrollments.")
public class CourseController {

    private final CourseService courseService;
    private final StudyGroupService studyGroupService;
    private final EnrollmentService enrollmentService;

    public CourseController(CourseService courseService,
                            StudyGroupService studyGroupService,
                            EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.studyGroupService = studyGroupService;
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a course", description = "Creates a course from the supplied course data.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Course created.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "The request body is malformed or is not valid UTF-8 JSON."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller does not have the TUTOR or ADMIN role.")
    })
    public Course create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Course data encoded as UTF-8 JSON.",
                    required = true,
                    content = @Content(mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Course.class),
                            examples = @ExampleObject(value = "{\"title\":\"Distributed Systems\",\"description\":\"Course overview\",\"subject\":\"Computer Science\",\"level\":\"Undergraduate\",\"tutorId\":4}")))
            @Valid @RequestBody Course course) {
        return courseService.create(course);
    }

    @GetMapping
    @Operation(summary = "List courses", description = "Returns the available courses.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Courses returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller has no recognized SKILLOOM role.")
    })
    public List<Course> findAll() {
        return courseService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a course", description = "Returns one course by its numeric identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Course returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller has no recognized SKILLOOM role."),
            @ApiResponse(responseCode = "400", description = "The path identifier is not a valid integer."),
            @ApiResponse(responseCode = "404", description = "No course exists with this identifier.")
    })
    public Course findById(
            @Parameter(description = "Numeric course identifier.", example = "1") @PathVariable Long id) {
        return courseService.findById(id);
    }

    @GetMapping("/{id}/groups")
    @Operation(summary = "List groups for a course", description = "Returns the study groups associated with a course.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Study groups returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller has no recognized SKILLOOM role."),
            @ApiResponse(responseCode = "400", description = "The course path identifier is not a valid integer."),
            @ApiResponse(responseCode = "404", description = "No course exists with this identifier.")
    })
    public List<StudyGroup> findGroupsByCourseId(
            @Parameter(description = "Numeric course identifier.", example = "1") @PathVariable Long id) {
        return studyGroupService.findByCourseId(id);
    }

    @GetMapping("/{id}/enrollments")
    @Operation(summary = "List the enrollments of a course",
            description = "The tutor of the course or an admin sees every enrollment. A student only sees their own.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrollments returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "This course belongs to another tutor."),
            @ApiResponse(responseCode = "404", description = "No course exists with this identifier."),
            @ApiResponse(responseCode = "503", description = "MS2 is unavailable, so the student cannot be identified.")
    })
    public List<EnrollmentResponse> findEnrollmentsByCourseId(
            @Parameter(description = "Numeric course identifier.", example = "1") @PathVariable Long id) {
        return enrollmentService.findByCourse(id);
    }

    @PostMapping("/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enroll a student", description = "Creates an ACTIVE enrollment after verifying the course and student profile.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Enrollment created.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "The course ID or studentId is invalid, or the JSON body is malformed or not valid UTF-8."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller has no recognized SKILLOOM role."),
            @ApiResponse(responseCode = "404", description = "The course or student profile was not found."),
            @ApiResponse(responseCode = "409", description = "The student is already enrolled in this course."),
            @ApiResponse(responseCode = "503", description = "MS2 could not verify the student profile.")
    })
    public EnrollmentResponse enroll(
                                     @Parameter(description = "Numeric course identifier.", example = "1") @PathVariable Long id,
                                     @io.swagger.v3.oas.annotations.parameters.RequestBody(
                                             description = "Student profile ID in UTF-8 JSON.",
                                             required = true,
                                             content = @Content(mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = EnrollmentRequest.class),
                                                     examples = @ExampleObject(value = "{\"studentId\":1}")))
                                     @Valid @RequestBody EnrollmentRequest request) {
        return enrollmentService.enroll(id, request.studentId());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a course", description = "Updates the editable course fields for the supplied course identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Course updated.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "The path identifier is invalid, or the request body is malformed or not valid UTF-8 JSON."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller does not have the TUTOR or ADMIN role."),
            @ApiResponse(responseCode = "404", description = "No course exists with this identifier.")
    })
    public Course update(
            @Parameter(description = "Numeric course identifier.", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Editable course fields encoded as UTF-8 JSON. The course ID is supplied in the path.",
                    required = true,
                    content = @Content(mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Course.class),
                            examples = @ExampleObject(value = "{\"title\":\"Distributed Systems\",\"description\":\"Updated course overview\",\"subject\":\"Computer Science\",\"level\":\"Undergraduate\"}")))
            @Valid @RequestBody Course input) {
        return courseService.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a course", description = "Deletes a course by its numeric identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Course deleted."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller does not have the TUTOR or ADMIN role."),
            @ApiResponse(responseCode = "400", description = "The path identifier is not a valid integer."),
            @ApiResponse(responseCode = "404", description = "No course exists with this identifier.")
    })
    public void delete(
            @Parameter(description = "Numeric course identifier.", example = "1") @PathVariable Long id) {
        courseService.delete(id);
    }
}
