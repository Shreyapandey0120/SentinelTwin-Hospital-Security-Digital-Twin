package com.sentineltwin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentineltwin.atpe.AssessmentResult;
import com.sentineltwin.atpe.ScoringInput;
import com.sentineltwin.atpe.ThreatPrioritizationEngine;
import com.sentineltwin.config.AtpeProperties;
import com.sentineltwin.dto.AlertDtos.AlertResponse;
import com.sentineltwin.dto.AlertDtos.RealtimeMessage;
import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.EventDtos.SecurityEventResponse;
import com.sentineltwin.dto.IncidentDtos.IncidentSummary;
import com.sentineltwin.entity.Alert;
import com.sentineltwin.entity.Incident;
import com.sentineltwin.entity.IncidentHistory;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.SecurityEvent;
import com.sentineltwin.entity.ThreatAssessment;
import com.sentineltwin.enums.IncidentStatus;
import com.sentineltwin.repository.AlertRepository;
import com.sentineltwin.repository.IncidentHistoryRepository;
import com.sentineltwin.repository.IncidentRepository;
import com.sentineltwin.repository.SecurityEventRepository;
import com.sentineltwin.repository.ThreatAssessmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class SecurityEventService {

    private final SecurityEventRepository events;
    private final ThreatAssessmentRepository assessments;
    private final IncidentRepository incidents;
    private final IncidentHistoryRepository history;
    private final AlertRepository alerts;
    private final ThreatPrioritizationEngine engine;
    private final AtpeProperties atpeProperties;
    private final RoomStateService roomStateService;
    private final HospitalQueryService hospitalQueryService;
    private final RealtimePublisher realtimePublisher;
    private final ObjectMapper objectMapper;

    public SecurityEventService(SecurityEventRepository events,
                                ThreatAssessmentRepository assessments,
                                IncidentRepository incidents,
                                IncidentHistoryRepository history,
                                AlertRepository alerts,
                                ThreatPrioritizationEngine engine,
                                AtpeProperties atpeProperties,
                                RoomStateService roomStateService,
                                HospitalQueryService hospitalQueryService,
                                RealtimePublisher realtimePublisher,
                                ObjectMapper objectMapper) {
        this.events = events;
        this.assessments = assessments;
        this.incidents = incidents;
        this.history = history;
        this.alerts = alerts;
        this.engine = engine;
        this.atpeProperties = atpeProperties;
        this.roomStateService = roomStateService;
        this.hospitalQueryService = hospitalQueryService;
        this.realtimePublisher = realtimePublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ProcessedEventResponse process(ProcessCommand command) {
        Instant since = Instant.now().minus(Duration.ofMinutes(atpeProperties.getCorroborationWindowMinutes()));
        int corroborating = (int) events.countRecent(command.room(), command.eventType(), since);
        double confidence = command.detectionConfidence() == null ? 1.0 : command.detectionConfidence();

        AssessmentResult assessmentResult = engine.assess(new ScoringInput(
                command.room().getSensitivityLevel(),
                command.authorization(),
                command.eventType(),
                command.personContext(),
                confidence,
                command.cameraEvidence(),
                command.sensorEvidence(),
                corroborating
        ));

        SecurityEvent event = new SecurityEvent();
        event.setEventType(command.eventType());
        event.setRoom(command.room());
        event.setPerson(command.person());
        event.setVisit(command.visit());
        event.setDetectionConfidence(confidence);
        event.setCameraEvidence(command.cameraEvidence());
        event.setSensorEvidence(command.sensorEvidence());
        event.setDescription(clip(command.description(), 500));
        event.setSource(command.source());
        event.setAuthorizationStatus(command.authorization());
        event.setCamera(command.camera());
        event.setSensor(command.sensor());
        event = events.save(event);

        ThreatAssessment assessment = new ThreatAssessment();
        assessment.setSecurityEvent(event);
        assessment.setScore(assessmentResult.score());
        assessment.setCategory(assessmentResult.category());
        assessment.setExplanation(assessmentResult.explanation());
        assessment.setIncidentRecommended(assessmentResult.incidentRecommended());
        try {
            assessment.setFactorsJson(objectMapper.writeValueAsString(assessmentResult.factors()));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not store threat factors", exception);
        }
        assessment = assessments.save(assessment);

        Incident incident = null;
        Room room = command.room();
        if (assessmentResult.incidentRecommended()) {
            incident = new Incident();
            incident.setSecurityEvent(event);
            incident.setThreatAssessment(assessment);
            incident.setRoom(room);
            incident.setPerson(command.person());
            incident.setEventType(command.eventType());
            incident.setThreatScore(assessmentResult.score());
            incident.setThreatCategory(assessmentResult.category());
            incident.setDescription(clip(command.description(), 500));
            incident.setStatus(IncidentStatus.OPEN);
            incident = incidents.save(incident);

            IncidentHistory opened = new IncidentHistory();
            opened.setIncident(incident);
            opened.setFromStatus(null);
            opened.setToStatus(IncidentStatus.OPEN);
            opened.setNote("Incident opened from security event " + event.getId());
            opened.setActor(command.actor());
            history.save(opened);

            room = roomStateService.recalculate(room);

            Alert alert = new Alert();
            alert.setIncident(incident);
            alert.setRoom(room);
            alert.setSeverity(assessmentResult.category());
            alert.setTitle(room.getName() + " · " + assessmentResult.category().name());
            alert.setMessage(clip(room.getName() + " is " + room.getSecurityStatus().name()
                    + ". " + command.eventType().name().replace('_', ' ')
                    + " scored " + assessmentResult.score() + " (" + assessmentResult.category().name() + ").", 500));
            alert.setReadFlag(false);
            alert = alerts.save(alert);

            realtimePublisher.publishAfterCommit(new RealtimeMessage(
                    "INCIDENT_CREATED",
                    toAlert(alert),
                    toIncidentSummary(incident),
                    hospitalQueryService.toSummary(room)
            ));
        }

        return new ProcessedEventResponse(
                event.getId(),
                event.getEventType().name(),
                event.getSource().name(),
                event.getAuthorizationStatus().name(),
                room.getId(),
                room.getName(),
                room.getSecurityStatus().name(),
                command.person() == null ? null : command.person().getId(),
                command.person() == null ? null : command.person().getFullName(),
                command.visit() == null ? null : command.visit().getId(),
                confidence,
                assessmentResult.score(),
                assessmentResult.category().name(),
                assessmentResult.explanation(),
                assessmentResult.factors(),
                incident != null,
                incident == null ? null : incident.getId(),
                incident == null ? null : incident.getStatus().name(),
                event.getDescription()
        );
    }

    @Transactional(readOnly = true)
    public List<SecurityEventResponse> recent() {
        return events.findTop10ByOrderByCreatedAtDesc().stream().map(this::toEventResponse).toList();
    }

    public SecurityEventResponse toEventResponse(SecurityEvent event) {
        return new SecurityEventResponse(
                event.getId(),
                event.getEventType().name(),
                event.getRoom().getId(),
                event.getRoom().getName(),
                event.getPerson() == null ? null : event.getPerson().getId(),
                event.getPerson() == null ? null : event.getPerson().getFullName(),
                event.getVisit() == null ? null : event.getVisit().getId(),
                event.getDetectionConfidence(),
                event.isCameraEvidence(),
                event.isSensorEvidence(),
                event.getDescription(),
                event.getSource().name(),
                event.getAuthorizationStatus() == null ? null : event.getAuthorizationStatus().name(),
                event.getCreatedAt(),
                event.getCamera() == null ? null : event.getCamera().getId(),
                event.getCamera() == null ? null : event.getCamera().getName(),
                event.getSensor() == null ? null : event.getSensor().getId(),
                event.getSensor() == null ? null : event.getSensor().getName()
        );
    }

    public IncidentSummary toIncidentSummary(Incident incident) {
        return new IncidentSummary(
                incident.getId(),
                incident.getSecurityEvent().getId(),
                incident.getRoom().getId(),
                incident.getRoom().getName(),
                incident.getPerson() == null ? null : incident.getPerson().getId(),
                incident.getPerson() == null ? null : incident.getPerson().getFullName(),
                incident.getEventType().name(),
                incident.getThreatScore(),
                incident.getThreatCategory().name(),
                incident.getDescription(),
                incident.getStatus().name(),
                incident.getAssignedOfficer() == null ? null : incident.getAssignedOfficer().getFullName(),
                incident.getCreatedAt(),
                incident.getAcknowledgedAt(),
                incident.getResolvedAt()
        );
    }

    private AlertResponse toAlert(Alert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getIncident().getId(),
                alert.getRoom().getId(),
                alert.getRoom().getName(),
                alert.getTitle(),
                alert.getMessage(),
                alert.getSeverity().name(),
                alert.isReadFlag(),
                alert.getCreatedAt()
        );
    }

    static String clip(String value, int max) {
        if (value == null || value.isBlank()) {
            return "Security event";
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.length() <= max) {
            return trimmed;
        }
        return trimmed.substring(0, max - 3) + "...";
    }
}
