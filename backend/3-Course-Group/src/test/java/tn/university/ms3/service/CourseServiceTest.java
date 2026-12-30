package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.entity.Course;
import tn.university.ms3.repository.CourseRepository;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseService courseService;

    @Test
    void createClearsClientIdAndSavesCourse() {
        Course input = course(99L, "Java", "Description", "Programming", "Advanced");
        Course saved = course(1L, "Java", "Description", "Programming", "Advanced");
        when(courseRepository.save(input)).thenReturn(saved);

        Course result = courseService.create(input);

        assertSame(saved, result);
        assertNull(input.getId());
        verify(courseRepository).save(input);
    }

    @Test
    void findAllReturnsRepositoryCourses() {
        List<Course> courses = List.of(course(1L, "Java", null, null, null));
        when(courseRepository.findAll()).thenReturn(courses);

        assertSame(courses, courseService.findAll());
    }

    @Test
    void findByIdReturnsCourseWhenFound() {
        Course course = course(1L, "Java", null, null, null);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));

        assertSame(course, courseService.findById(1L));
    }

    @Test
    void findByIdReturnsNotFoundWhenMissing() {
        when(courseRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> courseService.findById(404L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateCopiesEditableFieldsAndSavesExistingCourse() {
        Course existing = course(1L, "Old title", "Old description", "Old subject", "Basic");
        Course input = course(88L, "New title", "New description", "New subject", "Advanced");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(courseRepository.save(existing)).thenReturn(existing);

        Course result = courseService.update(1L, input);

        assertSame(existing, result);
        assertEquals(1L, result.getId());
        assertEquals("New title", result.getTitle());
        assertEquals("New description", result.getDescription());
        assertEquals("New subject", result.getSubject());
        assertEquals("Advanced", result.getLevel());
        verify(courseRepository).save(existing);
    }

    @Test
    void updateMissingCourseReturnsNotFoundWithoutSaving() {
        when(courseRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> courseService.update(404L, course(null, "New title", null, null, null)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void deleteExistingCourseDeletesIt() {
        when(courseRepository.existsById(1L)).thenReturn(true);

        courseService.delete(1L);

        verify(courseRepository).deleteById(1L);
    }

    @Test
    void deleteMissingCourseReturnsNotFoundWithoutDeleting() {
        when(courseRepository.existsById(404L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> courseService.delete(404L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(courseRepository, never()).deleteById(404L);
    }

    private Course course(Long id, String title, String description, String subject, String level) {
        Course course = new Course();
        course.setId(id);
        course.setTitle(title);
        course.setDescription(description);
        course.setSubject(subject);
        course.setLevel(level);
        return course;
    }
}
