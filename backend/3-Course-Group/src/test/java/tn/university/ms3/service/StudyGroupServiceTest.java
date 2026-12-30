package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import feign.FeignException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.dto.AddGroupMemberRequest;
import tn.university.ms3.dto.GroupMemberResponse;
import tn.university.ms3.dto.UpdateGroupMembersRequest;
import tn.university.ms3.entity.GroupMember;
import tn.university.ms3.entity.MemberRole;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.GroupMemberRepository;
import tn.university.ms3.repository.StudyGroupRepository;

@ExtendWith(MockitoExtension.class)
class StudyGroupServiceTest {

    @Mock
    private StudyGroupRepository studyGroupRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @Mock
    private Ms2HelloClient ms2HelloClient;

    @InjectMocks
    private StudyGroupService studyGroupService;

    @Test
    void findByCourseIdReturnsGroupsWhenCourseExists() {
        StudyGroup group = new StudyGroup();
        when(courseRepository.existsById(7L)).thenReturn(true);
        when(studyGroupRepository.findByCourseId(7L)).thenReturn(List.of(group));

        List<StudyGroup> result = studyGroupService.findByCourseId(7L);

        assertEquals(List.of(group), result);
        verify(studyGroupRepository).findByCourseId(7L);
    }

    @Test
    void findByCourseIdReturnsNotFoundWhenCourseDoesNotExist() {
        when(courseRepository.existsById(7L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.findByCourseId(7L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(studyGroupRepository, never()).findByCourseId(7L);
    }

    @Test
    void updateMembersAddsNewMemberAndKeepsExistingMember() {
        StudyGroup group = group(3L);
        GroupMember existing = member(11L, MemberRole.OWNER, group);
        GroupMember added = member(22L, MemberRole.MEMBER, group);
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByStudyGroupId(3L)).thenReturn(List.of(existing), List.of(existing, added));

        List<GroupMemberResponse> result = studyGroupService.updateMembers(
                3L, new UpdateGroupMembersRequest(List.of(new AddGroupMemberRequest(22L, MemberRole.MEMBER)), List.of()));

        assertEquals(2, result.size());
        assertEquals(MemberRole.OWNER, result.get(0).role());
        assertEquals(MemberRole.MEMBER, result.get(1).role());
        verify(ms2HelloClient).verifyProfile(22L);
        verify(groupMemberRepository).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
        verify(groupMemberRepository, never()).deleteAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
    }

    @Test
    void updateMembersRemovesOnlyExplicitMember() {
        StudyGroup group = group(3L);
        GroupMember first = member(11L, MemberRole.MEMBER, group);
        GroupMember second = member(22L, MemberRole.OWNER, group);
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByStudyGroupId(3L)).thenReturn(List.of(first, second), List.of(second));

        List<GroupMemberResponse> result = studyGroupService.updateMembers(
                3L, new UpdateGroupMembersRequest(List.of(), List.of(11L)));

        assertEquals(1, result.size());
        assertEquals(22L, result.get(0).userId());
        verify(groupMemberRepository).deleteAll(List.of(first));
        verify(ms2HelloClient, never()).verifyProfile(22L);
    }

    @Test
    void addingExistingMemberDoesNotVerifyOrChangeItsRole() {
        StudyGroup group = group(3L);
        GroupMember existing = member(11L, MemberRole.MEMBER, group);
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByStudyGroupId(3L)).thenReturn(List.of(existing), List.of(existing));

        List<GroupMemberResponse> result = studyGroupService.updateMembers(
                3L, new UpdateGroupMembersRequest(List.of(new AddGroupMemberRequest(11L, MemberRole.OWNER)), List.of()));

        assertEquals(1, result.size());
        assertEquals(MemberRole.MEMBER, result.get(0).role());
        verify(ms2HelloClient, never()).verifyProfile(11L);
        verify(groupMemberRepository, never()).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
    }

    @Test
    void duplicateIdsAreRejectedBeforeAnyRepositoryWrite() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.updateMembers(3L,
                        new UpdateGroupMembersRequest(
                                List.of(new AddGroupMemberRequest(11L, MemberRole.MEMBER),
                                        new AddGroupMemberRequest(11L, MemberRole.OWNER)),
                                List.of())));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(studyGroupRepository, never()).findWithCourseById(3L);
        verify(groupMemberRepository, never()).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
        verify(ms2HelloClient, never()).verifyProfile(11L);
    }

    @Test
    void idsInBothListsAreRejected() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.updateMembers(3L,
                        new UpdateGroupMembersRequest(
                                List.of(new AddGroupMemberRequest(11L, MemberRole.MEMBER)), List.of(11L))));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(studyGroupRepository, never()).findWithCourseById(3L);
    }

    @Test
    void missingMs2ProfileReturnsNotFoundWithoutSavingMembers() {
        StudyGroup group = group(3L);
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByStudyGroupId(3L)).thenReturn(List.of());
        FeignException notFound = org.mockito.Mockito.mock(FeignException.class);
        when(notFound.status()).thenReturn(404);
        doThrow(notFound).when(ms2HelloClient).verifyProfile(99L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.updateMembers(
                        3L, new UpdateGroupMembersRequest(
                                List.of(new AddGroupMemberRequest(99L, MemberRole.MEMBER)), List.of())));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(groupMemberRepository, never()).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
        verify(groupMemberRepository, never()).deleteAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
    }

    @Test
    void unavailableMs2ReturnsServiceUnavailableWithoutSavingMembers() {
        StudyGroup group = group(3L);
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByStudyGroupId(3L)).thenReturn(List.of());
        FeignException unavailable = org.mockito.Mockito.mock(FeignException.class);
        when(unavailable.status()).thenReturn(503);
        doThrow(unavailable).when(ms2HelloClient).verifyProfile(99L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.updateMembers(
                        3L, new UpdateGroupMembersRequest(
                                List.of(new AddGroupMemberRequest(99L, MemberRole.MEMBER)), List.of())));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(groupMemberRepository, never()).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
        verify(groupMemberRepository, never()).deleteAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
    }

    @Test
    void forbiddenProfileVerificationIsReturnedAsForbiddenWithoutSavingMembers() {
        StudyGroup group = group(3L);
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByStudyGroupId(3L)).thenReturn(List.of());
        FeignException forbidden = org.mockito.Mockito.mock(FeignException.class);
        when(forbidden.status()).thenReturn(403);
        doThrow(forbidden).when(ms2HelloClient).verifyProfile(99L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.updateMembers(
                        3L, new UpdateGroupMembersRequest(
                                List.of(new AddGroupMemberRequest(99L, MemberRole.MEMBER)), List.of())));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(groupMemberRepository, never()).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
        verify(groupMemberRepository, never()).deleteAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
    }

    @Test
    void missingGroupReturnsNotFoundBeforeProfileVerification() {
        when(studyGroupRepository.findWithCourseById(3L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyGroupService.updateMembers(
                        3L, new UpdateGroupMembersRequest(
                                List.of(new AddGroupMemberRequest(99L, MemberRole.MEMBER)), List.of())));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(ms2HelloClient, never()).verifyProfile(99L);
        verify(groupMemberRepository, never()).saveAll(
                org.mockito.ArgumentMatchers.<Iterable<GroupMember>>any());
    }

    private StudyGroup group(Long id) {
        StudyGroup group = new StudyGroup();
        group.setId(id);
        return group;
    }

    private GroupMember member(Long userId, MemberRole role, StudyGroup group) {
        GroupMember member = new GroupMember();
        member.setUserId(userId);
        member.setRole(role);
        member.setStudyGroup(group);
        return member;
    }
}
