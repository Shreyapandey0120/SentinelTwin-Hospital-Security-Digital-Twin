package com.sentineltwin.repository;

import com.sentineltwin.entity.Incident;
import com.sentineltwin.entity.IncidentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentHistoryRepository extends JpaRepository<IncidentHistory, Long> {
    List<IncidentHistory> findByIncidentOrderByCreatedAtAsc(Incident incident);
}
