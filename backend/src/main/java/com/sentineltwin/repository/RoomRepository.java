package com.sentineltwin.repository;

import com.sentineltwin.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByCode(String code);

    List<Room> findByFloorIdOrderByNameAsc(Long floorId);

    List<Room> findAllByOrderByNameAsc();
}
