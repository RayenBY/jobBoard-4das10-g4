package tn.university.ms3.repository;
import tn.university.ms3.entity.StudyGroup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StudyGroupRepository extends JpaRepository<StudyGroup,Long> {
 @EntityGraph(attributePaths = "course")
 List<StudyGroup> findByCourseId(Long courseId);

 @EntityGraph(attributePaths = "course")
 Optional<StudyGroup> findWithCourseById(Long id);
}
