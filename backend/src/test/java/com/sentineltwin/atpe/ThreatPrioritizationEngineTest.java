package com.sentineltwin.atpe;

import com.sentineltwin.config.AtpeProperties;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;
import com.sentineltwin.enums.SensitivityLevel;
import com.sentineltwin.enums.ThreatCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ThreatPrioritizationEngineTest {

    private ThreatPrioritizationEngine engine;

    @BeforeEach
    void setUp() {
        AtpeProperties properties = new AtpeProperties();
        properties.setIncidentThreshold(25);
        properties.setSensitivity(Map.of(
                "PUBLIC", 0.15,
                "MODERATE", 0.55,
                "HIGH", 0.80,
                "CRITICAL", 1.0
        ));
        properties.setAuthorization(Map.of(
                "AUTHORIZED", 0.0,
                "NOT_APPLICABLE", 0.35,
                "UNKNOWN", 0.65,
                "UNAUTHORIZED", 1.0
        ));
        properties.setEventSeverity(Map.of(
                "AUTHORIZED_ENTRY", 0.0,
                "SUSPICIOUS_ACTIVITY", 0.62,
                "UNAUTHORIZED_ACCESS", 0.88,
                "DANGEROUS_OBJECT", 0.94,
                "FIRE_ALARM", 1.0
        ));
        properties.setPersonContext(Map.of(
                "STAFF", 0.10,
                "VISITOR", 0.35,
                "NONE", 0.25,
                "UNKNOWN", 0.75
        ));
        properties.setMinimumScores(Map.of(
                "FIRE_ALARM", 88,
                "DANGEROUS_OBJECT", 76
        ));
        engine = new ThreatPrioritizationEngine(properties);
    }

    @Test
    void routineAuthorizedEntryDoesNotRecommendIncident() {
        AssessmentResult moderateResult = engine.assess(new ScoringInput(
                SensitivityLevel.MODERATE,
                AuthorizationContext.AUTHORIZED,
                EventType.AUTHORIZED_ENTRY,
                PersonContext.VISITOR,
                1.0,
                true,
                true,
                0
        ));

        assertThat(moderateResult.incidentRecommended()).isFalse();
        assertThat(moderateResult.score()).isEqualTo(25);

        AssessmentResult publicResult = engine.assess(new ScoringInput(
                SensitivityLevel.PUBLIC,
                AuthorizationContext.AUTHORIZED,
                EventType.AUTHORIZED_ENTRY,
                PersonContext.VISITOR,
                1.0,
                true,
                true,
                0
        ));

        assertThat(publicResult.incidentRecommended()).isFalse();
        assertThat(publicResult.category()).isEqualTo(ThreatCategory.LOW);
    }

    @Test
    void unauthorizedAccessInIcuTriggersCriticalIncident() {
        AssessmentResult result = engine.assess(new ScoringInput(
                SensitivityLevel.CRITICAL,
                AuthorizationContext.UNAUTHORIZED,
                EventType.UNAUTHORIZED_ACCESS,
                PersonContext.VISITOR,
                1.0,
                true,
                true,
                0
        ));

        assertThat(result.incidentRecommended()).isTrue();
        assertThat(result.score()).isGreaterThanOrEqualTo(75);
        assertThat(result.category()).isEqualTo(ThreatCategory.CRITICAL);
        assertThat(result.factors()).hasSize(6);
    }

    @Test
    void fireAlarmEnforcesSafetyFloor() {
        AssessmentResult result = engine.assess(new ScoringInput(
                SensitivityLevel.PUBLIC,
                AuthorizationContext.NOT_APPLICABLE,
                EventType.FIRE_ALARM,
                PersonContext.NONE,
                0.80,
                false,
                true,
                0
        ));

        assertThat(result.score()).isGreaterThanOrEqualTo(88);
        assertThat(result.category()).isEqualTo(ThreatCategory.CRITICAL);
        assertThat(result.incidentRecommended()).isTrue();
    }

    @Test
    void dangerousObjectEnforcesSafetyFloor() {
        AssessmentResult result = engine.assess(new ScoringInput(
                SensitivityLevel.PUBLIC,
                AuthorizationContext.UNKNOWN,
                EventType.DANGEROUS_OBJECT,
                PersonContext.UNKNOWN,
                0.90,
                true,
                false,
                0
        ));

        assertThat(result.score()).isGreaterThanOrEqualTo(76);
        assertThat(result.category()).isEqualTo(ThreatCategory.CRITICAL);
        assertThat(result.incidentRecommended()).isTrue();
    }
}
