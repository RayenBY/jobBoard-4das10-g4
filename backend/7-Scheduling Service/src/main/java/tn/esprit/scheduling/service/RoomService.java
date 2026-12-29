package tn.esprit.scheduling.service;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Room;
import tn.esprit.scheduling.repository.RoomRepository;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;

    public List<Room> findAll() {
        return roomRepository.findAll();
    }

    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room " + id + " not found"));
    }

    public Room create(Room room) {
        room.setId(null);
        return roomRepository.save(room);
    }

    public Room update(Long id, Room room) {
        findById(id);
        room.setId(id);
        return roomRepository.save(room);
    }

    // A room used by a session is protected by the foreign key: 409
    public void delete(Long id) {
        findById(id);
        roomRepository.deleteById(id);
    }
}
