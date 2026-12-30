package tn.university.ms3.service;

import feign.FeignException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.client.Ms2FeignExceptionMapper;
import tn.university.ms3.dto.AddGroupMemberRequest;
import tn.university.ms3.dto.GroupMemberResponse;
import tn.university.ms3.dto.UpdateGroupMembersRequest;
import tn.university.ms3.entity.GroupMember;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.GroupMemberRepository;
import tn.university.ms3.repository.StudyGroupRepository;
import tn.university.ms3.security.CurrentUser;

@Service
public class StudyGroupService {

    private final StudyGroupRepository studyGroupRepository;
    private final CourseRepository courseRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final Ms2HelloClient ms2HelloClient;

    public StudyGroupService(StudyGroupRepository studyGroupRepository,
                             CourseRepository courseRepository,
                             GroupMemberRepository groupMemberRepository,
                             Ms2HelloClient ms2HelloClient) {
        this.studyGroupRepository = studyGroupRepository;
        this.courseRepository = courseRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.ms2HelloClient = ms2HelloClient;
    }

    public StudyGroup findById(Long id) {
        return studyGroupRepository.findWithCourseById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Study group not found"));
    }

    public List<StudyGroup> findByCourseId(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found");
        }
        return studyGroupRepository.findByCourseId(courseId);
    }

    @Transactional
    public List<GroupMemberResponse> updateMembers(Long groupId, UpdateGroupMembersRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        List<AddGroupMemberRequest> additions = request.add() == null ? List.of() : request.add();
        List<Long> removals = request.remove() == null ? List.of() : request.remove();
        Set<Long> addIds = collectAddIds(additions);
        Set<Long> removeIds = collectRemoveIds(removals);

        Set<Long> overlappingIds = new HashSet<>(addIds);
        overlappingIds.retainAll(removeIds);
        if (!overlappingIds.isEmpty()) {
            throw badRequest("A userId cannot appear in both add and remove");
        }

        StudyGroup group = studyGroupRepository.findWithCourseById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Study group not found"));
        CurrentUser.requireCourseOwner(group.getCourse());
        List<GroupMember> currentMembers = groupMemberRepository.findByStudyGroupId(groupId);
        Set<Long> currentUserIds = new HashSet<>();
        currentMembers.forEach(member -> currentUserIds.add(member.getUserId()));

        List<AddGroupMemberRequest> newMembers = additions.stream()
                .filter(member -> !currentUserIds.contains(member.userId()))
                .toList();

        long remaining = currentMembers.stream()
                .filter(member -> !removeIds.contains(member.getUserId()))
                .count();
        if (!newMembers.isEmpty() && group.getCapacity() != null
                && remaining + newMembers.size() > group.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The group is limited to " + group.getCapacity() + " members");
        }

        // Verify every new profile before any database write is performed.
        newMembers.forEach(member -> verifyProfile(member.userId()));

        List<GroupMember> membersToSave = new ArrayList<>();
        for (AddGroupMemberRequest requestMember : newMembers) {
            GroupMember member = new GroupMember();
            member.setUserId(requestMember.userId());
            member.setRole(requestMember.role());
            member.setStudyGroup(group);
            membersToSave.add(member);
        }

        if (!membersToSave.isEmpty()) {
            groupMemberRepository.saveAll(membersToSave);
        }

        List<GroupMember> membersToRemove = currentMembers.stream()
                .filter(member -> removeIds.contains(member.getUserId()))
                .toList();
        if (!membersToRemove.isEmpty()) {
            groupMemberRepository.deleteAll(membersToRemove);
        }

        return groupMemberRepository.findByStudyGroupId(groupId).stream()
                .map(member -> new GroupMemberResponse(
                        member.getId(), member.getUserId(), member.getRole(), member.getJoinedAt()))
                .toList();
    }

    private Set<Long> collectAddIds(List<AddGroupMemberRequest> additions) {
        Set<Long> userIds = new HashSet<>();
        for (AddGroupMemberRequest member : additions) {
            if (member == null || member.userId() == null || member.userId() <= 0 || member.role() == null) {
                throw badRequest("Each added member requires a positive userId and a role");
            }
            if (!userIds.add(member.userId())) {
                throw badRequest("Duplicate userId in add");
            }
        }
        return userIds;
    }

    private Set<Long> collectRemoveIds(List<Long> removals) {
        Set<Long> userIds = new HashSet<>();
        for (Long userId : removals) {
            if (userId == null || userId <= 0) {
                throw badRequest("Each removed member requires a positive userId");
            }
            if (!userIds.add(userId)) {
                throw badRequest("Duplicate userId in remove");
            }
        }
        return userIds;
    }

    private void verifyProfile(Long userId) {
        try {
            ms2HelloClient.verifyProfile(userId);
        } catch (FeignException exception) {
            throw Ms2FeignExceptionMapper.toResponseStatusException(
                    exception, "Profile not found: " + userId);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
