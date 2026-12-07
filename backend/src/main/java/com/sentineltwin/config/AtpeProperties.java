package com.sentineltwin.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "sentineltwin.atpe")
public class AtpeProperties {

    private int incidentThreshold = 25;
    private int corroborationWindowMinutes = 15;
    private Weights weights = new Weights();
    private Thresholds thresholds = new Thresholds();
    private Map<String, Double> sensitivity = new LinkedHashMap<>();
    private Map<String, Double> authorization = new LinkedHashMap<>();
    private Map<String, Double> eventSeverity = new LinkedHashMap<>();
    private Map<String, Double> personContext = new LinkedHashMap<>();
    private Evidence evidence = new Evidence();
    private Map<String, Integer> minimumScores = new LinkedHashMap<>();

    @PostConstruct
    void validateWeights() {
        double sum = weights.getRoomSensitivity()
                + weights.getAuthorization()
                + weights.getEventSeverity()
                + weights.getPersonContext()
                + weights.getDetectionConfidence()
                + weights.getSupportingEvidence();
        if (Math.abs(sum - 100.0) > 0.001) {
            throw new IllegalStateException("ATPE weights must sum to 100. Current sum is " + sum);
        }
    }

    public int getIncidentThreshold() {
        return incidentThreshold;
    }

    public void setIncidentThreshold(int incidentThreshold) {
        this.incidentThreshold = incidentThreshold;
    }

    public int getCorroborationWindowMinutes() {
        return corroborationWindowMinutes;
    }

    public void setCorroborationWindowMinutes(int corroborationWindowMinutes) {
        this.corroborationWindowMinutes = corroborationWindowMinutes;
    }

    public Weights getWeights() {
        return weights;
    }

    public void setWeights(Weights weights) {
        this.weights = weights;
    }

    public Thresholds getThresholds() {
        return thresholds;
    }

    public void setThresholds(Thresholds thresholds) {
        this.thresholds = thresholds;
    }

    public Map<String, Double> getSensitivity() {
        return sensitivity;
    }

    public void setSensitivity(Map<String, Double> sensitivity) {
        this.sensitivity = sensitivity;
    }

    public Map<String, Double> getAuthorization() {
        return authorization;
    }

    public void setAuthorization(Map<String, Double> authorization) {
        this.authorization = authorization;
    }

    public Map<String, Double> getEventSeverity() {
        return eventSeverity;
    }

    public void setEventSeverity(Map<String, Double> eventSeverity) {
        this.eventSeverity = eventSeverity;
    }

    public Map<String, Double> getPersonContext() {
        return personContext;
    }

    public void setPersonContext(Map<String, Double> personContext) {
        this.personContext = personContext;
    }

    public Evidence getEvidence() {
        return evidence;
    }

    public void setEvidence(Evidence evidence) {
        this.evidence = evidence;
    }

    public Map<String, Integer> getMinimumScores() {
        return minimumScores;
    }

    public void setMinimumScores(Map<String, Integer> minimumScores) {
        this.minimumScores = minimumScores;
    }

    public static class Weights {
        private double roomSensitivity = 24;
        private double authorization = 32;
        private double eventSeverity = 28;
        private double personContext = 6;
        private double detectionConfidence = 5;
        private double supportingEvidence = 5;

        public double getRoomSensitivity() {
            return roomSensitivity;
        }

        public void setRoomSensitivity(double roomSensitivity) {
            this.roomSensitivity = roomSensitivity;
        }

        public double getAuthorization() {
            return authorization;
        }

        public void setAuthorization(double authorization) {
            this.authorization = authorization;
        }

        public double getEventSeverity() {
            return eventSeverity;
        }

        public void setEventSeverity(double eventSeverity) {
            this.eventSeverity = eventSeverity;
        }

        public double getPersonContext() {
            return personContext;
        }

        public void setPersonContext(double personContext) {
            this.personContext = personContext;
        }

        public double getDetectionConfidence() {
            return detectionConfidence;
        }

        public void setDetectionConfidence(double detectionConfidence) {
            this.detectionConfidence = detectionConfidence;
        }

        public double getSupportingEvidence() {
            return supportingEvidence;
        }

        public void setSupportingEvidence(double supportingEvidence) {
            this.supportingEvidence = supportingEvidence;
        }
    }

    public static class Thresholds {
        private int lowMax = 24;
        private int mediumMax = 49;
        private int highMax = 74;

        public int getLowMax() {
            return lowMax;
        }

        public void setLowMax(int lowMax) {
            this.lowMax = lowMax;
        }

        public int getMediumMax() {
            return mediumMax;
        }

        public void setMediumMax(int mediumMax) {
            this.mediumMax = mediumMax;
        }

        public int getHighMax() {
            return highMax;
        }

        public void setHighMax(int highMax) {
            this.highMax = highMax;
        }
    }

    public static class Evidence {
        private double camera = 0.45;
        private double sensor = 0.45;
        private double corroborationStep = 0.15;
        private double corroborationCap = 0.30;

        public double getCamera() {
            return camera;
        }

        public void setCamera(double camera) {
            this.camera = camera;
        }

        public double getSensor() {
            return sensor;
        }

        public void setSensor(double sensor) {
            this.sensor = sensor;
        }

        public double getCorroborationStep() {
            return corroborationStep;
        }

        public void setCorroborationStep(double corroborationStep) {
            this.corroborationStep = corroborationStep;
        }

        public double getCorroborationCap() {
            return corroborationCap;
        }

        public void setCorroborationCap(double corroborationCap) {
            this.corroborationCap = corroborationCap;
        }
    }
}
