package com.sentineltwin.repository;

import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.VisitStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface VisitRepository extends JpaRepository<Visit, Long> {

    @EntityGraph(attributePaths = {"person", "destinationRoom"})
    List<Visit> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"person", "destinationRoom"})
    List<Visit> findByStatusOrderByCreatedAtDesc(VisitStatus status);

    @EntityGraph(attributePaths = {"person", "destinationRoom"})
    List<Visit> findByPersonAndStatusOrderByCreatedAtDesc(Person person, VisitStatus status);

    @Query("select v from Visit v where v.status = com.sentineltwin.enums.VisitStatus.ACTIVE and v.expiresAt < :now")
    List<Visit> findDueForExpiry(@Param("now") Instant now);
}
