package com.sentineltwin.entity;

import com.sentineltwin.enums.ThreatCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "threat_assessments")
public class ThreatAssessment extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "security_event_id", nullable = false, unique = true)
    private SecurityEvent securityEvent;

    @Column(nullable = false)
    private int score;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ThreatCategory category;

    @Column(nullable = false, columnDefinition = "text")
    private String factorsJson;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(nullable = false)
    private boolean incidentRecommended;

    public SecurityEvent getSecurityEvent() {
        return securityEvent;
    }

    public void setSecurityEvent(SecurityEvent securityEvent) {
        this.securityEvent = securityEvent;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public ThreatCategory getCategory() {
        return category;
    }

    public void setCategory(ThreatCategory category) {
        this.category = category;
    }

    public String getFactorsJson() {
        return factorsJson;
    }

    public void setFactorsJson(String factorsJson) {
        this.factorsJson = factorsJson;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public boolean isIncidentRecommended() {
        return incidentRecommended;
    }

    public void setIncidentRecommended(boolean incidentRecommended) {
        this.incidentRecommended = incidentRecommended;
    }
}
