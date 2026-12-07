package com.sentineltwin.service;

import com.sentineltwin.dto.VisitorDtos.PermissionResponse;
import com.sentineltwin.dto.VisitorDtos.RegisterVisitorRequest;
import com.sentineltwin.dto.VisitorDtos.VisitResponse;
import com.sentineltwin.entity.Credential;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.RoomPermission;
import com.sentineltwin.entity.UserAccount;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.CredentialStatus;
import com.sentineltwin.enums.PersonType;
import com.sentineltwin.enums.VisitStatus;
import com.sentineltwin.exception.ApiException;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.CredentialRepository;
import com.sentineltwin.repository.PersonRepository;
import com.sentineltwin.repository.RoomPermissionRepository;
import com.sentineltwin.repository.RoomRepository;
import com.sentineltwin.repository.VisitRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class VisitorService {

    private final PersonRepository persons;
    private final VisitRepository visits;
    private final CredentialRepository credentials;
    private final RoomPermissionRepository permissions;
    private final RoomRepository rooms;
    private final CurrentUserService currentUserService;

    public VisitorService(PersonRepository persons,
                          VisitRepository visits,
                          CredentialRepository credentials,
                          RoomPermissionRepository permissions,
                          RoomRepository rooms,
                          CurrentUserService currentUserService) {
        this.persons = persons;
        this.visits = visits;
        this.credentials = credentials;
        this.permissions = permissions;
        this.rooms = rooms;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public VisitResponse register(RegisterVisitorRequest request) {
        if (!request.expiresAt().isAfter(request.startsAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry must be after the visit start");
        }
        if (!request.expiresAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry must be in the future");
        }
        Room destination = rooms.findById(request.destinationRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Destination room not found"));

        UserAccount actor = currentUserService.require();
        Person person = new Person();
        person.setFullName(request.fullName().trim());
        person.setPhone(request.phone().trim());
        person.setEmail(blankToNull(request.email()));
        person.setPersonType(PersonType.VISITOR);
        person = persons.save(person);

        Instant now = Instant.now();
        Visit visit = new Visit();
        visit.setPerson(person);
        visit.setPurpose(request.purpose());
        visit.setDestinationRoom(destination);
        visit.setHostName(blankToNull(request.hostName()));
        visit.setStartsAt(request.startsAt());
        visit.setExpiresAt(request.expiresAt());
        visit.setNotes(blankToNull(request.notes()));
        visit.setCreatedBy(actor);
        visit.setStatus(request.startsAt().isAfter(now) ? VisitStatus.SCHEDULED : VisitStatus.ACTIVE);
        visit = visits.save(visit);

        Credential credential = new Credential();
        credential.setVisit(visit);
        credential.setToken(UUID.randomUUID().toString());
        credential.setStatus(CredentialStatus.ACTIVE);
        credential.setExpiresAt(request.expiresAt());
        credentials.save(credential);

        Set<Long> roomIds = new LinkedHashSet<>();
        roomIds.add(destination.getId());
        if (request.additionalRoomIds() != null) {
            roomIds.addAll(request.additionalRoomIds());
        }
        for (Long roomId : roomIds) {
            Room room = rooms.findById(roomId)
                    .orElseThrow(() -> new ResourceNotFoundException("Permission room not found: " + roomId));
            RoomPermission permission = new RoomPermission();
            permission.setVisit(visit);
            permission.setRoom(room);
            permission.setGranted(true);
            permission.setValidFrom(request.startsAt());
            permission.setValidUntil(request.expiresAt());
            permissions.save(permission);
        }
        return toResponse(visit);
    }

    @Transactional
    public List<VisitResponse> list(VisitStatus status) {
        expireDueVisits();
        List<Visit> found = status == null
                ? visits.findAllByOrderByCreatedAtDesc()
                : visits.findByStatusOrderByCreatedAtDesc(status);
        return found.stream().map(this::toResponse).toList();
    }

    @Transactional
    public VisitResponse get(Long id) {
        expireDueVisits();
        return toResponse(requireVisit(id));
    }

    @Transactional
    public VisitResponse revoke(Long id) {
        Visit visit = requireVisit(id);
        if (visit.getStatus() == VisitStatus.REVOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "Visit is already revoked");
        }
        if (visit.getStatus() == VisitStatus.EXPIRED) {
            throw new ApiException(HttpStatus.CONFLICT, "Visit is already expired");
        }
        visit.setStatus(VisitStatus.REVOKED);
        visit.setRevokedAt(Instant.now());
        credentials.findByVisit(visit).ifPresent(credential -> {
            credential.setStatus(CredentialStatus.REVOKED);
            credential.setRevokedAt(Instant.now());
        });
        return toResponse(visit);
    }

    @Transactional
    public void expireDueVisits() {
        Instant now = Instant.now();
        for (Visit visit : visits.findDueForExpiry(now)) {
            visit.setStatus(VisitStatus.EXPIRED);
            credentials.findByVisit(visit).ifPresent(credential -> {
                if (credential.getStatus() == CredentialStatus.ACTIVE) {
                    credential.setStatus(CredentialStatus.EXPIRED);
                }
            });
        }
    }

    public Visit requireVisit(Long id) {
        return visits.findById(id).orElseThrow(() -> new ResourceNotFoundException("Visit not found"));
    }

    public VisitResponse toResponse(Visit visit) {
        Credential credential = credentials.findByVisit(visit).orElse(null);
        List<PermissionResponse> permissionResponses = new ArrayList<>();
        for (RoomPermission permission : permissions.findByVisit(visit)) {
            permissionResponses.add(new PermissionResponse(
                    permission.getRoom().getId(),
                    permission.getRoom().getName(),
                    permission.getRoom().getCode(),
                    permission.isGranted(),
                    permission.getValidFrom(),
                    permission.getValidUntil()
            ));
        }
        Person person = visit.getPerson();
        return new VisitResponse(
                visit.getId(),
                person.getId(),
                person.getFullName(),
                person.getPhone(),
                person.getEmail(),
                visit.getPurpose().name(),
                visit.getDestinationRoom().getId(),
                visit.getDestinationRoom().getName(),
                visit.getHostName(),
                visit.getStatus().name(),
                visit.getStartsAt(),
                visit.getExpiresAt(),
                visit.getNotes(),
                credential == null ? null : credential.getToken(),
                credential == null ? null : credential.getStatus().name(),
                credential == null ? null : credential.getExpiresAt(),
                permissionResponses,
                visit.getCreatedAt()
        );
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
