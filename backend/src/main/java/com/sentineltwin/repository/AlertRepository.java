package com.sentineltwin.repository;

import com.sentineltwin.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findTop30ByOrderByCreatedAtDesc();
}
