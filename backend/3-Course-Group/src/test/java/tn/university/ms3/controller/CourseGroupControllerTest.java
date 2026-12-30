package tn.university.ms3.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.entity.Course;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.service.CourseService;
import tn.university.ms3.service.EnrollmentService;
import tn.university.ms3.service.StudyGroupService;

class CourseGroupControllerTest {

    private StudyGroupService studyGroupService;
    private EnrollmentService enrollmentService;
    private CourseService courseService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        studyGroupService = mock(StudyGroupService.class);
        courseService = mock(CourseService.class);
        enrollmentService = mock(EnrollmentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new CourseController(courseService, studyGroupService, enrollmentService)).build();
    }

    @Test
    void createCourseReturnsCreatedAndCourseJson() throws Exception {
        Course course = course(10L, "Java", "Advanced Java", "Programming", "Advanced");
        when(courseService.create(org.mockito.ArgumentMatchers.any(Course.class))).thenReturn(course);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Java\",\"description\":\"Advanced Java\","
                                + "\"subject\":\"Programming\",\"level\":\"Advanced\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Java"))
                .andExpect(jsonPath("$.subject").value("Programming"));
    }

    @Test
    void listCoursesReturnsOkAndCourseJson() throws Exception {
        when(courseService.findAll()).thenReturn(List.of(course(10L, "Java", "Description", "Programming", "Advanced")));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].title").value("Java"));
    }

    @Test
    void findCourseByIdReturnsOkAndCourseJson() throws Exception {
        when(courseService.findById(10L)).thenReturn(course(10L, "Java", "Description", "Programming", "Advanced"));

        mockMvc.perform(get("/api/courses/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Java"));
    }

    @Test
    void findCourseByIdReturnsNotFoundWhenMissing() throws Exception {
        when(courseService.findById(404L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/courses/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateCourseReturnsOkAndUpdatedCourseJson() throws Exception {
        when(courseService.update(org.mockito.ArgumentMatchers.eq(10L), org.mockito.ArgumentMatchers.any(Course.class)))
                .thenReturn(course(10L, "Spring", "Updated", "Frameworks", "Intermediate"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/courses/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Spring\",\"description\":\"Updated\","
                                + "\"subject\":\"Frameworks\",\"level\":\"Intermediate\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Spring"))
                .andExpect(jsonPath("$.level").value("Intermediate"));
    }

    @Test
    void updateCourseReturnsNotFoundWhenMissing() throws Exception {
        when(courseService.update(org.mockito.ArgumentMatchers.eq(404L), org.mockito.ArgumentMatchers.any(Course.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/courses/404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Spring\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateCourseReturnsBadRequestForMalformedJson() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/courses/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Spring\",\"tutorId\":\"not-a-number\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCourseReturnsBadRequestForMalformedJson() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteCourseReturnsNoContent() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/courses/10"))
                .andExpect(status().isNoContent());

        verify(courseService).delete(10L);
    }

    @Test
    void deleteMissingCourseReturnsNotFound() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(courseService).delete(404L);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/courses/404"))
                .andExpect(status().isNotFound());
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

    @Test
    void getGroupsByCourseReturnsOkAndGroups() throws Exception {
        StudyGroup group = new StudyGroup();
        group.setId(3L);
        group.setName("Study group");
        when(studyGroupService.findByCourseId(7L)).thenReturn(List.of(group));

        mockMvc.perform(get("/api/courses/7/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].name").value("Study group"));
    }

    @Test
    void getGroupsByCourseReturnsNotFoundWhenCourseDoesNotExist() throws Exception {
        when(studyGroupService.findByCourseId(7L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/courses/7/groups"))
                .andExpect(status().isNotFound());
    }

    @Test
    void enrollReturnsCreatedWithEnrollment() throws Exception {
        when(enrollmentService.enroll(7L, 42L)).thenReturn(
                new EnrollmentResponse(9L, 7L, 42L, 0.0, EnrollmentStatus.ACTIVE,
                        java.time.LocalDateTime.parse("2026-12-29T10:15:30"), null));

        mockMvc.perform(post("/api/courses/7/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":42}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.studentId").value(42))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void enrollReturnsBadRequestForInvalidJson() throws Exception {
        mockMvc.perform(post("/api/courses/7/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"not-a-number\"}"))
                .andExpect(status().isBadRequest());
    }
}
