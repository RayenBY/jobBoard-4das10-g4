package tn.esprit.scheduling.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.scheduling.model.Session;
import tn.esprit.scheduling.model.SessionType;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByGroupId(Long groupId);
    Optional<Session> findFirstByGroupIdAndType(Long groupId, SessionType type);

    // Two time slots overlap when each one starts before the other ends
    @Query("""
            select count(s) > 0 from Session s
            where s.room.id = :roomId
              and s.status <> tn.esprit.scheduling.model.SessionStatus.CANCELLED
              and s.startAt < :endAt and s.endAt > :startAt
              and s.id <> :excludedId
            """)
    boolean isRoomBusy(@Param("roomId") Long roomId, @Param("startAt") LocalDateTime startAt,
                       @Param("endAt") LocalDateTime endAt, @Param("excludedId") Long excludedId);
}
