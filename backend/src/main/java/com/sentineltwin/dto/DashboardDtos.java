package com.sentineltwin.dto;

import com.sentineltwin.dto.EventDtos.SecurityEventResponse;
import com.sentineltwin.dto.HospitalDtos.RoomSummary;

import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {
    }

    public record DashboardSummary(
            String hospitalName,
            long totalRooms,
            long activeVisits,
            long openIncidents,
            long criticalIncidents,
            List<RoomSummary> rooms,
            List<SecurityEventResponse> recentEvents
    ) {
    }
}
