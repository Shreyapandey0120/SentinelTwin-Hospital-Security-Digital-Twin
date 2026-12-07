package com.sentineltwin.repository;

import com.sentineltwin.entity.Camera;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CameraRepository extends JpaRepository<Camera, Long> {
    List<Camera> findByRoomIdOrderByNameAsc(Long roomId);
}
