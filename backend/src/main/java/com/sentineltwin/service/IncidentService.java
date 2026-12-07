package com.sentineltwin.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentineltwin.atpe.ScoreFactor;
import com.sentineltwin.dto.AlertDtos.RealtimeMessage;
import com.sentineltwin.dto.IncidentDtos.HistoryItem;
import com.sentineltwin.dto.IncidentDtos.IncidentDetail;
import com.sentineltwin.dto.IncidentDtos.IncidentSummary;
import com.sentineltwin.dto.IncidentDtos.StatusNoteRequest;
import com.sentineltwin.entity.Incident;
import com.sentineltwin.entity.IncidentHistory;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.UserAccount;
import com.sentineltwin.enums.IncidentStatus;
import com.sentineltwin.enums.ThreatCategory;
import com.sentineltwin.exception.ApiException;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.IncidentHistoryRepository;
import com.sentineltwin.repository.IncidentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class IncidentService {

    private final IncidentRepository incidents;
    private final IncidentHistoryRepository history;
    private final SecurityEventService securityEventService;
    private final RoomStateService roomStateService;
    private final HospitalQueryService hospitalQueryService;
    private final RealtimePublisher realtimePublisher;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;

    public IncidentService(IncidentRepository incidents,
                           IncidentHistoryRepository history,
                           SecurityEventService securityEventService,
                           RoomStateService roomStateService,
                           HospitalQueryService hospitalQueryService,
                           RealtimePublisher realtimePublisher,
                           CurrentUserService currentUserService,
                           ObjectMapper objectMapper) {
        this.incidents = incidents;
        this.history = history;
        this.securityEventService = securityEventService;
        this.roomStateService = roomStateService;
        this.hospitalQueryService = hospitalQueryService;
        this.realtimePublisher = realtimePublisher;
        this.currentUserService = currentUserService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<IncidentSummary> list(IncidentStatus status, ThreatCategory category) {
        return incidents.search(status, category).stream().map(securityEventService::toIncidentSummary).toList();
    }

    @Transactional(readOnly = true)
    public IncidentDetail get(Long id) {
        Incident incident = require(id);
        return toDetail(incident);
    }

    @Transactional
    public IncidentDetail acknowledge(Long id, StatusNoteRequest request) {
        Incident incident = require(id);
        if (incident.getStatus() != IncidentStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Only an open incident can be acknowledged");
        }
        UserAccount actor = currentUserService.require();
        IncidentStatus from = incident.getStatus();
        incident.setStatus(IncidentStatus.ACKNOWLEDGED);
        incident.setAcknowledgedAt(Instant.now());
        incident.setAssignedOfficer(actor);
        addHistory(incident, from, IncidentStatus.ACKNOWLEDGED, note(request, "Acknowledged by " + actor.getFullName()), actor);
        publish("INCIDENT_UPDATED", incident);
        return toDetail(incident);
    }

    @Transactional
    public IncidentDetail resolve(Long id, StatusNoteRequest request) {
        Incident incident = require(id);
        if (incident.getStatus() != IncidentStatus.ACKNOWLEDGED) {
            throw new ApiException(HttpStatus.CONFLICT, "Acknowledge the incident before resolving it");
        }
        UserAccount actor = currentUserService.require();
        IncidentStatus from = incident.getStatus();
        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolvedAt(Instant.now());
        if (incident.getAssignedOfficer() == null) {
            incident.setAssignedOfficer(actor);
        }
        addHistory(incident, from, IncidentStatus.RESOLVED, note(request, "Resolved by " + actor.getFullName()), actor);
        Room room = roomStateService.recalculate(incident.getRoom());
        incident.setRoom(room);
        publish("INCIDENT_UPDATED", incident);
        return toDetail(incident);
    }

    private void publish(String type, Incident incident) {
        realtimePublisher.publishAfterCommit(new RealtimeMessage(
                type,
                null,
                securityEventService.toIncidentSummary(incident),
                hospitalQueryService.toSummary(incident.getRoom())
        ));
    }

    private void addHistory(Incident incident, IncidentStatus from, IncidentStatus to, String note, UserAccount actor) {
        IncidentHistory entry = new IncidentHistory();
        entry.setIncident(incident);
        entry.setFromStatus(from);
        entry.setToStatus(to);
        entry.setNote(note);
        entry.setActor(actor);
        history.save(entry);
    }

    private IncidentDetail toDetail(Incident incident) {
        List<ScoreFactor> factors;
        try {
            factors = objectMapper.readValue(incident.getThreatAssessment().getFactorsJson(), new TypeReference<>() {
            });
        } catch (Exception exception) {
            factors = List.of();
        }
        List<HistoryItem> items = history.findByIncidentOrderByCreatedAtAsc(incident).stream()
                .map(entry -> new HistoryItem(
                        entry.getId(),
                        entry.getFromStatus() == null ? null : entry.getFromStatus().name(),
                        entry.getToStatus().name(),
                        entry.getNote(),
                        entry.getActor() == null ? "System" : entry.getActor().getFullName(),
                        entry.getCreatedAt()
                ))
                .toList();
        return new IncidentDetail(
                securityEventService.toIncidentSummary(incident),
                incident.getThreatAssessment().getExplanation(),
                factors,
                items
        );
    }

    private Incident require(Long id) {
        return incidents.findById(id).orElseThrow(() -> new ResourceNotFoundException("Incident not found"));
    }

    private static String note(StatusNoteRequest request, String fallback) {
        if (request == null || request.note() == null || request.note().isBlank()) {
            return fallback;
        }
        return request.note().trim();
    }
}
