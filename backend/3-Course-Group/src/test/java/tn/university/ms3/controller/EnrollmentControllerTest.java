package tn.university.ms3.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.service.EnrollmentService;

class EnrollmentControllerTest {

    private EnrollmentService enrollmentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        enrollmentService = mock(EnrollmentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new EnrollmentController(enrollmentService)).build();
    }

    @Test
    void completeReturnsOkWithCompletedEnrollment() throws Exception {
        when(enrollmentService.complete(15L)).thenReturn(new EnrollmentResponse(
                15L, 3L, 42L, 0.0, EnrollmentStatus.COMPLETED,
                LocalDateTime.parse("2026-12-29T10:15:30"),
                LocalDateTime.parse("2026-12-29T11:15:30")));

        mockMvc.perform(post("/api/enrollments/15/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").exists());
    }
}
