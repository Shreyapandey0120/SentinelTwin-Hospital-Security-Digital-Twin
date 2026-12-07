package com.sentineltwin.repository;

import com.sentineltwin.entity.Incident;
import com.sentineltwin.entity.Room;
import com.sentineltwin.enums.IncidentStatus;
import com.sentineltwin.enums.ThreatCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    @Query("""
            select i from Incident i
            where (:status is null or i.status = :status)
              and (:category is null or i.threatCategory = :category)
            order by i.createdAt desc
            """)
    List<Incident> search(@Param("status") IncidentStatus status, @Param("category") ThreatCategory category);

    List<Incident> findByRoomAndStatusIn(Room room, Collection<IncidentStatus> statuses);

    long countByStatusIn(Collection<IncidentStatus> statuses);

    long countByStatusInAndThreatCategory(Collection<IncidentStatus> statuses, ThreatCategory category);

    long countByRoomAndStatusIn(Room room, Collection<IncidentStatus> statuses);
}
