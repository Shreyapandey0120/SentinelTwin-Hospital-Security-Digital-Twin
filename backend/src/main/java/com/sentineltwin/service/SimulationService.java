package com.sentineltwin.service;

import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.EventDtos.SimulateEventRequest;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.AccessDecision;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventSource;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.PersonRepository;
import com.sentineltwin.repository.VisitRepository;
import com.sentineltwin.service.AccessControlService.AccessOutcome;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SimulationService {

    private final HospitalQueryService hospitalQueryService;
    private final VisitRepository visits;
    private final PersonRepository persons;
    private final AccessControlService accessControlService;
    private final SecurityEventService securityEventService;
    private final CurrentUserService currentUserService;

    public SimulationService(HospitalQueryService hospitalQueryService,
                             VisitRepository visits,
                             PersonRepository persons,
                             AccessControlService accessControlService,
                             SecurityEventService securityEventService,
                             CurrentUserService currentUserService) {
        this.hospitalQueryService = hospitalQueryService;
        this.visits = visits;
        this.persons = persons;
        this.accessControlService = accessControlService;
        this.securityEventService = securityEventService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ProcessedEventResponse simulate(SimulateEventRequest request) {
        Room room = hospitalQueryService.requireRoom(request.roomId());
        Visit visit = null;
        Person person = null;
        if (request.visitId() != null) {
            visit = visits.findById(request.visitId()).orElseThrow(() -> new ResourceNotFoundException("Visit not found"));
            person = visit.getPerson();
        } else if (request.personId() != null) {
            person = persons.findById(request.personId()).orElseThrow(() -> new ResourceNotFoundException("Person not found"));
        }

        EventType eventType = request.eventType();
        AuthorizationContext authorization = AuthorizationContext.UNKNOWN;
        PersonContext personContext = person == null
                ? PersonContext.UNKNOWN
                : AccessControlService.personContext(person);
        String description = request.description() == null ? "" : request.description().trim();

        if (eventType == EventType.AUTHORIZED_ENTRY || eventType == EventType.UNAUTHORIZED_ACCESS) {
            if (visit == null) {
                eventType = EventType.UNAUTHORIZED_ACCESS;
                authorization = AuthorizationContext.UNAUTHORIZED;
                description = join(description, "Simulated access check had no registered visit, so entry is unauthorized.");
            } else {
                AccessOutcome outcome = accessControlService.evaluate(visit, null, room, false);
                boolean granted = outcome.decision() == AccessDecision.ACCESS_GRANTED;
                eventType = granted ? EventType.AUTHORIZED_ENTRY : EventType.UNAUTHORIZED_ACCESS;
                authorization = granted ? AuthorizationContext.AUTHORIZED : AuthorizationContext.UNAUTHORIZED;
                person = outcome.person();
                visit = outcome.visit();
                personContext = AccessControlService.personContext(person);
                description = join(description, outcome.message());
            }
        } else if (eventType == EventType.FIRE_ALARM) {
            authorization = AuthorizationContext.NOT_APPLICABLE;
            personContext = person == null ? PersonContext.NONE : personContext;
            description = join(description, "Simulated fire alarm. This score uses the configured fire-alarm severity and does not judge a person.");
        } else {
            description = join(description, "Simulated " + eventType.name().replace('_', ' ').toLowerCase()
                    + ". Camera or sensor flags are event evidence only.");
        }

        boolean camera = request.cameraEvidence() == null || request.cameraEvidence();
        boolean sensor = Boolean.TRUE.equals(request.sensorEvidence());
        return securityEventService.process(new ProcessCommand(
                eventType,
                room,
                person,
                visit,
                authorization,
                personContext,
                EventSource.SIMULATION,
                request.detectionConfidence(),
                camera,
                sensor,
                description,
                currentUserService.require(),
                null,
                null
        ));
    }

    private static String join(String left, String right) {
        if (left == null || left.isBlank()) {
            return right;
        }
        return left + " " + right;
    }
}
