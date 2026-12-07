package com.sentineltwin.repository;

import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.SecurityEvent;
import com.sentineltwin.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {
    List<SecurityEvent> findTop10ByOrderByCreatedAtDesc();

    @Query("""
            select count(e) from SecurityEvent e
            where e.room = :room and e.eventType = :type and e.createdAt >= :since
            """)
    long countRecent(@Param("room") Room room, @Param("type") EventType type, @Param("since") Instant since);
}
