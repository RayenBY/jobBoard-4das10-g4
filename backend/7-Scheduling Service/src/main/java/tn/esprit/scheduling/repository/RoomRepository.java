package tn.esprit.scheduling.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Room;

public interface RoomRepository extends JpaRepository<Room, Long> {
}
