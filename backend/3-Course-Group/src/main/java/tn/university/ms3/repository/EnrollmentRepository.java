package tn.university.ms3.repository;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
public interface EnrollmentRepository extends JpaRepository<Enrollment,Long> {
 List<Enrollment> findByCourseId(Long courseId);

 List<Enrollment> findByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

 boolean existsByCourseIdAndStudentId(Long courseId, Long studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollment e join fetch e.course where e.id = :id")
    Optional<Enrollment> findForCompletionById(@Param("id") Long id);
}
