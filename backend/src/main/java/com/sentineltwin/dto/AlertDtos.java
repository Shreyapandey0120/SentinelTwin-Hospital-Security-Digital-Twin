package com.sentineltwin.dto;

import com.sentineltwin.dto.HospitalDtos.RoomSummary;
import com.sentineltwin.dto.IncidentDtos.IncidentSummary;

import java.time.Instant;

public final class AlertDtos {
    private AlertDtos() {
    }

    public record AlertResponse(
            Long id,
            Long incidentId,
            Long roomId,
            String roomName,
            String title,
            String message,
            String severity,
            boolean read,
            Instant createdAt
    ) {
    }

    public record RealtimeMessage(
            String type,
            AlertResponse alert,
            IncidentSummary incident,
            RoomSummary room
    ) {
    }
}
