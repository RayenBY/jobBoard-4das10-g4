package tn.university.ms3.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import tn.university.ms3.dto.GroupMemberResponse;
import tn.university.ms3.dto.UpdateGroupMembersRequest;
import tn.university.ms3.entity.MemberRole;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.service.StudyGroupService;

class StudyGroupControllerTest {

    private StudyGroupService studyGroupService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        studyGroupService = mock(StudyGroupService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new StudyGroupController(studyGroupService)).build();
    }

    @Test
    void getGroupReturnsOkWhenGroupExists() throws Exception {
        StudyGroup group = new StudyGroup();
        group.setId(3L);
        group.setName("Study group");
        when(studyGroupService.findById(3L)).thenReturn(group);

        mockMvc.perform(get("/api/groups/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.name").value("Study group"));
    }

    @Test
    void getGroupReturnsNotFoundWhenGroupDoesNotExist() throws Exception {
        when(studyGroupService.findById(3L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/groups/3"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putMembersReturnsUpdatedMembersWithRoles() throws Exception {
        when(studyGroupService.updateMembers(eq(3L), any(UpdateGroupMembersRequest.class)))
                .thenReturn(List.of(new GroupMemberResponse(8L, 42L, MemberRole.MEMBER,
                        LocalDateTime.parse("2026-12-29T10:15:30"))));

        mockMvc.perform(put("/api/groups/3/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"add\":[{\"userId\":42,\"role\":\"MEMBER\"}],\"remove\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(8))
                .andExpect(jsonPath("$[0].userId").value(42))
                .andExpect(jsonPath("$[0].role").value("MEMBER"));
    }
}
