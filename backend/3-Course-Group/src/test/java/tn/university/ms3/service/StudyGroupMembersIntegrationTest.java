package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doNothing;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.dto.AddGroupMemberRequest;
import tn.university.ms3.dto.GroupMemberResponse;
import tn.university.ms3.dto.UpdateGroupMembersRequest;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.GroupMember;
import tn.university.ms3.entity.MemberRole;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.GroupMemberRepository;
import tn.university.ms3.repository.StudyGroupRepository;

@DataJpaTest
@Import(StudyGroupService.class)
class StudyGroupMembersIntegrationTest {

    @Autowired
    private StudyGroupService studyGroupService;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private StudyGroupRepository studyGroupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @MockitoBean
    private Ms2HelloClient ms2HelloClient;

    @Test
    void updateMembersPersistsAdditionAndTargetedRemoval() {
        Course course = new Course();
        course.setTitle("Integration test course");
        Course savedCourse = courseRepository.saveAndFlush(course);

        StudyGroup group = new StudyGroup();
        group.setName("Integration test group");
        group.setCourse(savedCourse);
        StudyGroup savedGroup = studyGroupRepository.saveAndFlush(group);

        GroupMember retained = new GroupMember();
        retained.setUserId(22L);
        retained.setRole(MemberRole.OWNER);
        retained.setStudyGroup(savedGroup);
        groupMemberRepository.saveAndFlush(retained);

        GroupMember removed = new GroupMember();
        removed.setUserId(11L);
        removed.setRole(MemberRole.MEMBER);
        removed.setStudyGroup(savedGroup);
        groupMemberRepository.saveAndFlush(removed);

        doNothing().when(ms2HelloClient).verifyProfile(33L);
        List<GroupMemberResponse> result = studyGroupService.updateMembers(
                savedGroup.getId(),
                new UpdateGroupMembersRequest(
                        List.of(new AddGroupMemberRequest(33L, MemberRole.MEMBER)), List.of(11L)));

        assertEquals(2, result.size());
        assertEquals(List.of(22L, 33L), result.stream().map(GroupMemberResponse::userId).sorted().toList());
        assertEquals(MemberRole.OWNER,
                result.stream().filter(member -> member.userId().equals(22L)).findFirst().orElseThrow().role());
        assertEquals(List.of(22L, 33L), groupMemberRepository.findByStudyGroupId(savedGroup.getId())
                .stream().map(GroupMember::getUserId).sorted().toList());
    }
}
