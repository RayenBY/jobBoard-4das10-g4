package tn.university.ms3.controller;

import java.util.List;
import jakarta.validation.Valid;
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
    public Course create(@RequestBody Course course) {
        return courseService.create(course);
    }

    @GetMapping
    public List<Course> findAll() {
        return courseService.findAll();
    }

    @GetMapping("/{id}")
    public Course findById(@PathVariable Long id) {
        return courseService.findById(id);
    }

    @GetMapping("/{id}/groups")
    public List<StudyGroup> findGroupsByCourseId(@PathVariable Long id) {
        return studyGroupService.findByCourseId(id);
    }

    @PostMapping("/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enroll(@PathVariable Long id,
                                     @Valid @RequestBody EnrollmentRequest request) {
        return enrollmentService.enroll(id, request.studentId());
    }

    @PutMapping("/{id}")
    public Course update(@PathVariable Long id, @RequestBody Course input) {
        return courseService.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        courseService.delete(id);
    }
}
