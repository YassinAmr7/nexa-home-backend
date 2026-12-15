package com.nexahome.repository;

import com.nexahome.entity.Room;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, String> {
    List<Room> findByFloorId(String floorId);
}
