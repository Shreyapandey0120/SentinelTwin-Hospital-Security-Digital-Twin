package com.sentineltwin.repository;

import com.sentineltwin.entity.SecurityEvent;
import com.sentineltwin.entity.ThreatAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ThreatAssessmentRepository extends JpaRepository<ThreatAssessment, Long> {
    Optional<ThreatAssessment> findBySecurityEvent(SecurityEvent securityEvent);
}
