package com.sentineltwin.service;

import com.sentineltwin.dto.DashboardDtos.DashboardSummary;
import com.sentineltwin.enums.ThreatCategory;
import com.sentineltwin.enums.VisitStatus;
import com.sentineltwin.repository.IncidentRepository;
import com.sentineltwin.repository.RoomRepository;
import com.sentineltwin.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final HospitalQueryService hospitalQueryService;
    private final RoomRepository rooms;
    private final VisitRepository visits;
    private final IncidentRepository incidents;
    private final SecurityEventService securityEventService;
    private final VisitorService visitorService;

    public DashboardService(HospitalQueryService hospitalQueryService,
                            RoomRepository rooms,
                            VisitRepository visits,
                            IncidentRepository incidents,
                            SecurityEventService securityEventService,
                            VisitorService visitorService) {
        this.hospitalQueryService = hospitalQueryService;
        this.rooms = rooms;
        this.visits = visits;
        this.incidents = incidents;
        this.securityEventService = securityEventService;
        this.visitorService = visitorService;
    }

    @Transactional
    public DashboardSummary summary() {
        visitorService.expireDueVisits();
        var hospital = hospitalQueryService.getHospital();
        return new DashboardSummary(
                hospital.name(),
                rooms.count(),
                visits.findByStatusOrderByCreatedAtDesc(VisitStatus.ACTIVE).size(),
                incidents.countByStatusIn(RoomStateService.OPEN_STATUSES),
                incidents.countByStatusInAndThreatCategory(RoomStateService.OPEN_STATUSES, ThreatCategory.CRITICAL),
                hospitalQueryService.listRooms(),
                securityEventService.recent()
        );
    }
}
