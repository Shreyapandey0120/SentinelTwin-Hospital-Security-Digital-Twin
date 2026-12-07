package com.sentineltwin.repository;

import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.RoomPermission;
import com.sentineltwin.entity.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomPermissionRepository extends JpaRepository<RoomPermission, Long> {
    Optional<RoomPermission> findByVisitAndRoom(Visit visit, Room room);

    List<RoomPermission> findByVisit(Visit visit);
}
