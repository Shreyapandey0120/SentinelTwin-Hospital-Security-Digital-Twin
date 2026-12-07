package com.sentineltwin.service;

import com.sentineltwin.entity.Incident;
import com.sentineltwin.entity.Room;
import com.sentineltwin.enums.IncidentStatus;
import com.sentineltwin.enums.SecurityStatus;
import com.sentineltwin.enums.ThreatCategory;
import com.sentineltwin.repository.IncidentRepository;
import com.sentineltwin.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
public class RoomStateService {

    public static final Collection<IncidentStatus> OPEN_STATUSES = List.of(IncidentStatus.OPEN, IncidentStatus.ACKNOWLEDGED);

    private final IncidentRepository incidents;
    private final RoomRepository rooms;

    public RoomStateService(IncidentRepository incidents, RoomRepository rooms) {
        this.incidents = incidents;
        this.rooms = rooms;
    }

    @Transactional
    public Room recalculate(Room room) {
        SecurityStatus status = SecurityStatus.NORMAL;
        for (Incident incident : incidents.findByRoomAndStatusIn(room, OPEN_STATUSES)) {
            if (incident.getThreatCategory() == ThreatCategory.CRITICAL) {
                status = SecurityStatus.CRITICAL;
                break;
            }
            if (incident.getThreatCategory() == ThreatCategory.HIGH || incident.getThreatCategory() == ThreatCategory.MEDIUM) {
                status = SecurityStatus.ALERT;
            }
        }
        room.setSecurityStatus(status);
        return rooms.save(room);
    }
}
