package com.sentineltwin.entity;

import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.IncidentStatus;
import com.sentineltwin.enums.ThreatCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "incidents")
public class Incident extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "security_event_id", nullable = false, unique = true)
    private SecurityEvent securityEvent;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "threat_assessment_id", nullable = false, unique = true)
    private ThreatAssessment threatAssessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "person_id")
    private Person person;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EventType eventType;

    @Column(nullable = false)
    private int threatScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ThreatCategory threatCategory;

    @Column(nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private IncidentStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_officer_id")
    private UserAccount assignedOfficer;

    private Instant acknowledgedAt;

    private Instant resolvedAt;

    public SecurityEvent getSecurityEvent() {
        return securityEvent;
    }

    public void setSecurityEvent(SecurityEvent securityEvent) {
        this.securityEvent = securityEvent;
    }

    public ThreatAssessment getThreatAssessment() {
        return threatAssessment;
    }

    public void setThreatAssessment(ThreatAssessment threatAssessment) {
        this.threatAssessment = threatAssessment;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public Person getPerson() {
        return person;
    }

    public void setPerson(Person person) {
        this.person = person;
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public int getThreatScore() {
        return threatScore;
    }

    public void setThreatScore(int threatScore) {
        this.threatScore = threatScore;
    }

    public ThreatCategory getThreatCategory() {
        return threatCategory;
    }

    public void setThreatCategory(ThreatCategory threatCategory) {
        this.threatCategory = threatCategory;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public UserAccount getAssignedOfficer() {
        return assignedOfficer;
    }

    public void setAssignedOfficer(UserAccount assignedOfficer) {
        this.assignedOfficer = assignedOfficer;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(Instant acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
