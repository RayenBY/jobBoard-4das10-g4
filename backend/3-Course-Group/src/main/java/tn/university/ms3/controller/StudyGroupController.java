package tn.university.ms3.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import java.util.List;
import tn.university.ms3.dto.GroupMemberResponse;
import tn.university.ms3.dto.UpdateGroupMembersRequest;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.service.StudyGroupService;

@RestController
@RequestMapping("/api/groups")
public class StudyGroupController {

    private final StudyGroupService studyGroupService;

    public StudyGroupController(StudyGroupService studyGroupService) {
        this.studyGroupService = studyGroupService;
    }

    @GetMapping("/{id}")
    public StudyGroup findById(@PathVariable Long id) {
        return studyGroupService.findById(id);
    }

    @PutMapping("/{id}/members")
    public List<GroupMemberResponse> updateMembers(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGroupMembersRequest request) {
        return studyGroupService.updateMembers(id, request);
    }
}
