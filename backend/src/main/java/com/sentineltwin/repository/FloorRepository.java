package com.sentineltwin.repository;

import com.sentineltwin.entity.Floor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FloorRepository extends JpaRepository<Floor, Long> {
    List<Floor> findByHospitalIdOrderByLevelNumberAsc(Long hospitalId);
}
