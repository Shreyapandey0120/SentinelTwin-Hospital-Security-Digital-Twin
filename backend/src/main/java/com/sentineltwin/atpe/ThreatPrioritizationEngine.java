package com.sentineltwin.atpe;

import com.sentineltwin.config.AtpeProperties;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.ThreatCategory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Explainable weighted scoring engine. This is not a trained machine-learning model.
 * Scores prioritize security response. They do not classify a person as dangerous.
 */
@Component
public class ThreatPrioritizationEngine {

    private final AtpeProperties properties;

    public ThreatPrioritizationEngine(AtpeProperties properties) {
        this.properties = properties;
    }

    public AssessmentResult assess(ScoringInput input) {
        AtpeProperties.Weights weights = properties.getWeights();
        List<ScoreFactor> factors = new ArrayList<>();

        double confidence = clamp01(input.detectionConfidence());
        double evidence = evidenceScore(input);

        add(factors, "roomSensitivity", input.sensitivity().name(), weights.getRoomSensitivity(),
                lookup(properties.getSensitivity(), input.sensitivity().name()),
                "Higher-sensitivity rooms raise priority. " + input.sensitivity().name() + " is the configured room sensitivity.");
        add(factors, "authorization", input.authorization().name(), weights.getAuthorization(),
                lookup(properties.getAuthorization(), input.authorization().name()),
                "Authorization is decided by the access-control rules, separately from this score.");
        add(factors, "eventSeverity", input.eventType().name(), weights.getEventSeverity(),
                lookup(properties.getEventSeverity(), input.eventType().name()),
                "Event type severity is a configured weight, not a learned prediction.");
        add(factors, "personContext", input.personContext().name(), weights.getPersonContext(),
                lookup(properties.getPersonContext(), input.personContext().name()),
                "Person context uses role or visitor registration only. It is not a judgment that anyone is dangerous.");
        add(factors, "detectionConfidence", String.format(Locale.US, "%.2f", confidence), weights.getDetectionConfidence(),
                confidence,
                "Detection confidence scales this factor. A camera detection is evidence about an event, not identity.");
        add(factors, "supportingEvidence", evidenceLabel(input), weights.getSupportingEvidence(),
                evidence,
                "Camera, sensor, and recent corroborating events of the same type in this room contribute as supporting evidence.");

        double raw = factors.stream().mapToDouble(ScoreFactor::contribution).sum();
        int score = (int) Math.round(clamp(raw, 0, 100));

        Integer floor = lookupInteger(properties.getMinimumScores(), input.eventType().name());
        if (floor != null && score < floor) {
            int raisedBy = floor - score;
            factors.add(new ScoreFactor(
                    "safetyFloor",
                    input.eventType().name(),
                    0,
                    0,
                    raisedBy,
                    "Configured minimum score for " + input.eventType().name() + " raised the result from " + score + " to " + floor + "."
            ));
            score = floor;
        }
        score = Math.max(0, Math.min(100, score));

        ThreatCategory category = categorize(score);
        boolean routineAuthorized = input.eventType() == EventType.AUTHORIZED_ENTRY
                && input.authorization() == AuthorizationContext.AUTHORIZED;
        boolean incident = !routineAuthorized && score >= properties.getIncidentThreshold();

        String explanation = buildExplanation(score, category, factors, incident, routineAuthorized);
        return new AssessmentResult(score, category, List.copyOf(factors), explanation, incident);
    }

    public ThreatCategory categorize(int score) {
        AtpeProperties.Thresholds thresholds = properties.getThresholds();
        if (score <= thresholds.getLowMax()) {
            return ThreatCategory.LOW;
        }
        if (score <= thresholds.getMediumMax()) {
            return ThreatCategory.MEDIUM;
        }
        if (score <= thresholds.getHighMax()) {
            return ThreatCategory.HIGH;
        }
        return ThreatCategory.CRITICAL;
    }

    public AtpeProperties properties() {
        return properties;
    }

    private double evidenceScore(ScoringInput input) {
        AtpeProperties.Evidence evidence = properties.getEvidence();
        double value = 0;
        if (input.cameraEvidence()) {
            value += evidence.getCamera();
        }
        if (input.sensorEvidence()) {
            value += evidence.getSensor();
        }
        double corroboration = Math.min(
                evidence.getCorroborationCap(),
                Math.max(0, input.corroboratingEvents()) * evidence.getCorroborationStep()
        );
        value += corroboration;
        return clamp01(value);
    }

    private static String evidenceLabel(ScoringInput input) {
        String sources = (input.cameraEvidence() ? "camera " : "") + (input.sensorEvidence() ? "sensor " : "");
        if (sources.isBlank()) {
            sources = "none ";
        }
        return sources.trim() + ", corroborating=" + input.corroboratingEvents();
    }

    private static void add(List<ScoreFactor> factors, String name, String input, double weight, double normalized, String note) {
        double bounded = clamp01(normalized);
        factors.add(new ScoreFactor(name, input, weight, bounded, round2(weight * bounded), note));
    }

    private static String buildExplanation(int score, ThreatCategory category, List<ScoreFactor> factors,
                                            boolean incident, boolean routineAuthorized) {
        StringBuilder text = new StringBuilder();
        text.append("SentinelTwin ATPE assigned a contextual priority of ")
                .append(score)
                .append(" (")
                .append(category)
                .append("). ");
        for (ScoreFactor factor : factors) {
            text.append(factor.factor())
                    .append(" (")
                    .append(factor.input())
                    .append(") contributed ")
                    .append(String.format(Locale.US, "%.1f", factor.contribution()))
                    .append(". ");
        }
        if (routineAuthorized) {
            text.append("A routine authorized entry is recorded and does not open an incident. ");
        } else if (incident) {
            text.append("The score meets the configured incident threshold, so an incident is opened. ");
        } else {
            text.append("The score is below the configured incident threshold, so no incident is opened. ");
        }
        text.append("This is a configurable rule-based score, not a trained model. ")
                .append("It does not establish that a person is dangerous. ")
                .append("Identity verification stays separate from credential and permission checks.");
        return text.toString();
    }

    private static double lookup(Map<String, Double> values, String key) {
        Double direct = find(values, key);
        if (direct == null) {
            throw new IllegalStateException("Missing ATPE configuration value for " + key);
        }
        return direct;
    }

    private static Integer lookupInteger(Map<String, Integer> values, String key) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static Double find(Map<String, Double> values, String key) {
        if (values == null) {
            return null;
        }
        if (values.containsKey(key)) {
            return values.get(key);
        }
        for (Map.Entry<String, Double> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static double clamp01(double value) {
        return clamp(value, 0, 1);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
