package com.sentineltwin.service;

import com.sentineltwin.dto.AccessDtos.AccessCheckRequest;
import com.sentineltwin.dto.AccessDtos.AccessDecisionResponse;
import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.entity.Credential;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.RoomPermission;
import com.sentineltwin.entity.Sensor;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.AccessDecision;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.CredentialStatus;
import com.sentineltwin.enums.EventSource;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;
import com.sentineltwin.enums.PersonType;
import com.sentineltwin.enums.SensorType;
import com.sentineltwin.enums.VisitStatus;
import com.sentineltwin.exception.ApiException;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.CredentialRepository;
import com.sentineltwin.repository.PersonRepository;
import com.sentineltwin.repository.RoomPermissionRepository;
import com.sentineltwin.repository.SensorRepository;
import com.sentineltwin.repository.VisitRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AccessControlService {

    private final HospitalQueryService hospitalQueryService;
    private final VisitRepository visits;
    private final CredentialRepository credentials;
    private final RoomPermissionRepository permissions;
    private final PersonRepository persons;
    private final SensorRepository sensors;
    private final VisitorService visitorService;
    private final SecurityEventService securityEventService;
    private final CurrentUserService currentUserService;

    public AccessControlService(HospitalQueryService hospitalQueryService,
                                VisitRepository visits,
                                CredentialRepository credentials,
                                RoomPermissionRepository permissions,
                                PersonRepository persons,
                                SensorRepository sensors,
                                VisitorService visitorService,
                                SecurityEventService securityEventService,
                                CurrentUserService currentUserService) {
        this.hospitalQueryService = hospitalQueryService;
        this.visits = visits;
        this.credentials = credentials;
        this.permissions = permissions;
        this.persons = persons;
        this.sensors = sensors;
        this.visitorService = visitorService;
        this.securityEventService = securityEventService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public AccessDecisionResponse decide(AccessCheckRequest request) {
        boolean hasToken = request.credentialToken() != null && !request.credentialToken().isBlank();
        if (!hasToken && request.visitId() == null && request.personId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide a visit, person, or credential token");
        }
        Room room = hospitalQueryService.requireRoom(request.roomId());
        Subject subject = resolve(request, hasToken);
        AccessOutcome outcome = evaluate(subject.visit(), subject.credential(), room, subject.missingCredential());
        boolean granted = outcome.decision() == AccessDecision.ACCESS_GRANTED;
        boolean doorSensor = sensors.findByRoomIdOrderByNameAsc(room.getId()).stream()
                .anyMatch(sensor -> sensor.isActive() && sensor.getSensorType() == SensorType.DOOR);

        ProcessedEventResponse processed = securityEventService.process(new ProcessCommand(
                granted ? EventType.AUTHORIZED_ENTRY : EventType.UNAUTHORIZED_ACCESS,
                room,
                outcome.person(),
                outcome.visit(),
                granted ? AuthorizationContext.AUTHORIZED : AuthorizationContext.UNAUTHORIZED,
                personContext(outcome.person()),
                EventSource.ACCESS_CONTROL,
                1.0,
                true,
                doorSensor,
                outcome.message() + " Staff confirmed this access check, so detection confidence is 1.00 and is not a camera identification.",
                currentUserService.require(),
                null,
                null
        ));

        return new AccessDecisionResponse(
                outcome.decision().name(),
                outcome.reasonCode(),
                outcome.message(),
                room.getId(),
                room.getName(),
                processed.roomSecurityStatus(),
                outcome.person() == null ? null : outcome.person().getId(),
                outcome.person() == null ? null : outcome.person().getFullName(),
                outcome.visit() == null ? null : outcome.visit().getId(),
                processed.eventId(),
                processed.incidentId(),
                processed.threatScore(),
                processed.threatCategory(),
                processed.explanation(),
                processed.factors()
        );
    }

    @Transactional
    public AccessOutcome evaluate(Visit visit, Credential credential, Room room, boolean missingCredential) {
        if (missingCredential) {
            return AccessOutcome.denied(null, null, "CREDENTIAL_NOT_FOUND",
                    "No credential matches this token. Possession of a pass is not identity, and this token is not valid.");
        }
        if (credential != null) {
            if (credential.getStatus() == CredentialStatus.REVOKED) {
                return AccessOutcome.denied(credential.getVisit(), credential.getVisit().getPerson(), "CREDENTIAL_REVOKED",
                        "The credential has been revoked. A revoked pass cannot authorize entry.");
            }
            if (credential.getStatus() == CredentialStatus.EXPIRED || credential.getExpiresAt().isBefore(Instant.now())) {
                credential.setStatus(CredentialStatus.EXPIRED);
                Visit credentialVisit = credential.getVisit();
                if (credentialVisit.getStatus() == VisitStatus.ACTIVE) {
                    credentialVisit.setStatus(VisitStatus.EXPIRED);
                }
                return AccessOutcome.denied(credentialVisit, credentialVisit.getPerson(), "CREDENTIAL_EXPIRED",
                        "The credential is past its expiry time.");
            }
            visit = credential.getVisit();
        }
        if (visit == null) {
            return AccessOutcome.denied(null, null, "NO_ACTIVE_VISIT", "No active visit is available for this person.");
        }
        refreshVisitStatus(visit);
        Person person = visit.getPerson();
        if (visit.getStatus() == VisitStatus.REVOKED) {
            return AccessOutcome.denied(visit, person, "VISIT_REVOKED", "The visit has been revoked.");
        }
        if (visit.getStatus() == VisitStatus.EXPIRED) {
            return AccessOutcome.denied(visit, person, "VISIT_EXPIRED", "The visit has expired.");
        }
        if (visit.getStatus() == VisitStatus.SCHEDULED) {
            return AccessOutcome.denied(visit, person, "VISIT_NOT_STARTED", "The visit has not started yet.");
        }
        if (visit.getStatus() != VisitStatus.ACTIVE) {
            return AccessOutcome.denied(visit, person, "VISIT_NOT_ACTIVE", "The visit is not active.");
        }

        RoomPermission permission = permissions.findByVisitAndRoom(visit, room).orElse(null);
        Instant now = Instant.now();
        if (permission == null || !permission.isGranted()) {
            String code = room.isRestricted() ? "ROOM_RESTRICTED" : "NO_ROOM_PERMISSION";
            return AccessOutcome.denied(visit, person, code,
                    person.getFullName() + " does not have permission to enter " + room.getName() + ".");
        }
        if (now.isBefore(permission.getValidFrom()) || !now.isBefore(permission.getValidUntil())) {
            return AccessOutcome.denied(visit, person, "PERMISSION_WINDOW",
                    "The room permission is outside its valid time window.");
        }
        return new AccessOutcome(
                AccessDecision.ACCESS_GRANTED,
                "PERMISSION_VALID",
                person.getFullName() + " is authorized to enter " + room.getName() + " for this visit.",
                visit,
                person
        );
    }

    private Subject resolve(AccessCheckRequest request, boolean hasToken) {
        if (hasToken) {
            Credential credential = credentials.findByToken(request.credentialToken().trim()).orElse(null);
            if (credential == null) {
                return new Subject(null, null, true);
            }
            return new Subject(credential.getVisit(), credential, false);
        }
        if (request.visitId() != null) {
            Visit visit = visits.findById(request.visitId())
                    .orElseThrow(() -> new ResourceNotFoundException("Visit not found"));
            return new Subject(visit, credentials.findByVisit(visit).orElse(null), false);
        }
        Person person = persons.findById(request.personId())
                .orElseThrow(() -> new ResourceNotFoundException("Person not found"));
        visitorService.expireDueVisits();
        List<Visit> active = visits.findByPersonAndStatusOrderByCreatedAtDesc(person, VisitStatus.ACTIVE);
        Visit visit = active.isEmpty() ? null : active.getFirst();
        Credential credential = visit == null ? null : credentials.findByVisit(visit).orElse(null);
        return new Subject(visit, credential, false);
    }

    private void refreshVisitStatus(Visit visit) {
        Instant now = Instant.now();
        if (visit.getStatus() == VisitStatus.ACTIVE && visit.getExpiresAt().isBefore(now)) {
            visit.setStatus(VisitStatus.EXPIRED);
            credentials.findByVisit(visit).ifPresent(credential -> {
                if (credential.getStatus() == CredentialStatus.ACTIVE) {
                    credential.setStatus(CredentialStatus.EXPIRED);
                }
            });
        }
    }

    static PersonContext personContext(Person person) {
        if (person == null) {
            return PersonContext.UNKNOWN;
        }
        if (person.getPersonType() == PersonType.STAFF) {
            return PersonContext.STAFF;
        }
        if (person.getPersonType() == PersonType.VISITOR) {
            return PersonContext.VISITOR;
        }
        return PersonContext.UNKNOWN;
    }

    private record Subject(Visit visit, Credential credential, boolean missingCredential) {
    }

    public record AccessOutcome(
            AccessDecision decision,
            String reasonCode,
            String message,
            Visit visit,
            Person person
    ) {
        static AccessOutcome denied(Visit visit, Person person, String reasonCode, String message) {
            return new AccessOutcome(AccessDecision.ACCESS_DENIED, reasonCode, message, visit, person);
        }
    }
}
