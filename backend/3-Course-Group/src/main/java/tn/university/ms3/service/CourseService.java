package tn.university.ms3.service;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.entity.Course;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.security.CurrentUser;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    public Course create(Course course) {
        course.setId(null);
        course.setOwnerAccountId(CurrentUser.accountId());
        return courseRepository.save(course);
    }

    public List<Course> findAll() {
        return courseRepository.findAll();
    }

    public Course findById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
    }

    public Course update(Long id, Course input) {
        Course course = findById(id);
        CurrentUser.requireCourseOwner(course);
        course.setTitle(input.getTitle());
        course.setDescription(input.getDescription());
        course.setSubject(input.getSubject());
        course.setLevel(input.getLevel());
        return courseRepository.save(course);
    }

    public void delete(Long id) {
        if (!courseRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found");
        }
        courseRepository.findById(id).ifPresent(CurrentUser::requireCourseOwner);
        try {
            courseRepository.deleteById(id);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This course still has students, groups or generation requests", exception);
        }
    }
}
