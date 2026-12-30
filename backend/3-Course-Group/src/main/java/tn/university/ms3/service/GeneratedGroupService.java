package tn.university.ms3.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms4ClusteringClient;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.GroupMember;
import tn.university.ms3.entity.MemberRole;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.GroupMemberRepository;
import tn.university.ms3.repository.StudyGroupRepository;

/** Saves the groups proposed by MS4 as real study groups: all of them, or none. */
@Service
public class GeneratedGroupService {

    private final CourseRepository courseRepository;
    private final StudyGroupRepository studyGroupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public GeneratedGroupService(CourseRepository courseRepository,
                                 StudyGroupRepository studyGroupRepository,
                                 GroupMemberRepository groupMemberRepository) {
        this.courseRepository = courseRepository;
        this.studyGroupRepository = studyGroupRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    @Transactional
    public List<StudyGroup> save(Long courseId, List<Ms4ClusteringClient.Assignment> assignments) {
        // Locks the course: two clicks at the same time cannot create the groups twice
        Course course = courseRepository.findForUpdateById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        List<Long> studentIds = assignments.stream().map(Ms4ClusteringClient.Assignment::userId).toList();
        if (groupMemberRepository.existsByStudyGroupCourseIdAndUserIdIn(courseId, studentIds)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "At least one of these students is already in a group of this course");
        }

        Map<Integer, List<Long>> studentsByGroup = assignments.stream().collect(Collectors.groupingBy(
                Ms4ClusteringClient.Assignment::groupIndex, TreeMap::new,
                Collectors.mapping(Ms4ClusteringClient.Assignment::userId, Collectors.toList())));
        List<StudyGroup> groups = new ArrayList<>();
        studentsByGroup.forEach((index, students) -> {
            StudyGroup group = new StudyGroup();
            group.setName("Groupe " + index);
            group.setCourse(course);
            groups.add(studyGroupRepository.save(group));
            students.forEach(studentId -> {
                GroupMember member = new GroupMember();
                member.setUserId(studentId);
                member.setRole(MemberRole.MEMBER);
                member.setStudyGroup(group);
                groupMemberRepository.save(member);
            });
        });
        return groups;
    }
}
