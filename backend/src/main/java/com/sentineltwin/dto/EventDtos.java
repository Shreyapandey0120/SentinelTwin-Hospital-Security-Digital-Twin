package com.sentineltwin.dto;

import com.sentineltwin.atpe.ScoreFactor;
import com.sentineltwin.enums.EventType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class EventDtos {
    private EventDtos() {
    }

    public record SimulateEventRequest(
            @NotNull EventType eventType,
            @NotNull Long roomId,
            Long visitId,
            Long personId,
            @DecimalMin("0.0") @DecimalMax("1.0") Double detectionConfidence,
            Boolean cameraEvidence,
            Boolean sensorEvidence,
            @Size(max = 500) String description
    ) {
    }

    public record SecurityEventResponse(
            Long id,
            String eventType,
            Long roomId,
            String roomName,
            Long personId,
            String personName,
            Long visitId,
            Double detectionConfidence,
            boolean cameraEvidence,
            boolean sensorEvidence,
            String description,
            String source,
            String authorizationStatus,
            Instant createdAt,
            Long cameraId,
            String cameraName,
            Long sensorId,
            String sensorName
    ) {
    }

    public record ProcessedEventResponse(
            Long eventId,
            String eventType,
            String source,
            String authorizationStatus,
            Long roomId,
            String roomName,
            String roomSecurityStatus,
            Long personId,
            String personName,
            Long visitId,
            Double detectionConfidence,
            int threatScore,
            String threatCategory,
            String explanation,
            List<ScoreFactor> factors,
            boolean incidentCreated,
            Long incidentId,
            String incidentStatus,
            String description
    ) {
    }
}
