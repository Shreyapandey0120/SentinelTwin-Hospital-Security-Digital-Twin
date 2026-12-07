package com.sentineltwin.dto;

import com.sentineltwin.atpe.ScoreFactor;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class IncidentDtos {
    private IncidentDtos() {
    }

    public record IncidentSummary(
            Long id,
            Long eventId,
            Long roomId,
            String roomName,
            Long personId,
            String personName,
            String eventType,
            int threatScore,
            String threatCategory,
            String description,
            String status,
            String assignedOfficer,
            Instant createdAt,
            Instant acknowledgedAt,
            Instant resolvedAt
    ) {
    }

    public record HistoryItem(
            Long id,
            String fromStatus,
            String toStatus,
            String note,
            String actorName,
            Instant createdAt
    ) {
    }

    public record IncidentDetail(
            IncidentSummary incident,
            String explanation,
            List<ScoreFactor> factors,
            List<HistoryItem> history
    ) {
    }

    public record StatusNoteRequest(@Size(max = 500) String note) {
    }
}
