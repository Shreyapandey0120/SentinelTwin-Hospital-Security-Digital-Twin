package com.sentineltwin.service;

import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.TelemetryDtos.DetectionNote;
import com.sentineltwin.dto.TelemetryDtos.VisionIngestRequest;
import com.sentineltwin.entity.Camera;
import com.sentineltwin.entity.Credential;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.AccessDecision;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventSource;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;
import com.sentineltwin.exception.ApiException;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.CameraRepository;
import com.sentineltwin.repository.CredentialRepository;
import com.sentineltwin.service.AccessControlService.AccessOutcome;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class VisionIngestService {

    private final HospitalQueryService hospitalQueryService;
    private final CameraRepository cameras;
    private final CredentialRepository credentials;
    private final AccessControlService accessControlService;
    private final SecurityEventService securityEventService;
    private final CurrentUserService currentUserService;

    public VisionIngestService(HospitalQueryService hospitalQueryService,
                               CameraRepository cameras,
                               CredentialRepository credentials,
                               AccessControlService accessControlService,
                               SecurityEventService securityEventService,
                               CurrentUserService currentUserService) {
        this.hospitalQueryService = hospitalQueryService;
        this.cameras = cameras;
        this.credentials = credentials;
        this.accessControlService = accessControlService;
        this.securityEventService = securityEventService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ProcessedEventResponse ingest(VisionIngestRequest request) {
        Room room = hospitalQueryService.requireRoom(request.roomId());
        Camera camera = resolveCamera(room, request.cameraId());
        Credential credential = firstKnownCredential(request.qrCodes());
        boolean dangerous = isDangerous(request);

        EventType eventType;
        AuthorizationContext authorization;
        Person person = null;
        Visit visit = null;
        PersonContext personContext = PersonContext.UNKNOWN;
        String decisionNote = "";

        if (credential != null) {
            AccessOutcome outcome = accessControlService.evaluate(credential.getVisit(), credential, room, false);
            person = outcome.person();
            visit = outcome.visit();
            personContext = AccessControlService.personContext(person);
            boolean granted = outcome.decision() == AccessDecision.ACCESS_GRANTED;
            if (dangerous) {
                eventType = EventType.DANGEROUS_OBJECT;
                authorization = AuthorizationContext.NOT_APPLICABLE;
                decisionNote = "A pass was visible (" + outcome.decision().name() + ", " + outcome.reasonCode()
                        + "). The score is for the detected object, not a judgment that the pass holder is dangerous.";
            } else {
                eventType = granted ? EventType.AUTHORIZED_ENTRY : EventType.UNAUTHORIZED_ACCESS;
                authorization = granted ? AuthorizationContext.AUTHORIZED : AuthorizationContext.UNAUTHORIZED;
                decisionNote = outcome.message();
            }
        } else if (dangerous) {
            eventType = EventType.DANGEROUS_OBJECT;
            authorization = AuthorizationContext.NOT_APPLICABLE;
            personContext = PersonContext.NONE;
            decisionNote = "Object evidence only. No enrolled pass was decoded, so no person is identified.";
        } else {
            eventType = request.recommendedEventType() == null
                    ? EventType.SUSPICIOUS_ACTIVITY
                    : request.recommendedEventType();
            if (eventType == EventType.AUTHORIZED_ENTRY) {
                eventType = EventType.SUSPICIOUS_ACTIVITY;
                decisionNote = "Vision suggested an authorized entry, but no enrolled pass was decoded.";
            }
            if (eventType == EventType.FIRE_ALARM) {
                authorization = AuthorizationContext.NOT_APPLICABLE;
                personContext = PersonContext.NONE;
            } else if (eventType == EventType.UNAUTHORIZED_ACCESS) {
                authorization = AuthorizationContext.UNAUTHORIZED;
            } else if (eventType == EventType.DANGEROUS_OBJECT) {
                authorization = AuthorizationContext.NOT_APPLICABLE;
                personContext = PersonContext.NONE;
            } else {
                eventType = EventType.SUSPICIOUS_ACTIVITY;
                authorization = AuthorizationContext.UNKNOWN;
            }
        }

        String cameraName = camera == null ? "unassigned camera" : camera.getName();
        String description = join(
                request.summary(),
                "CCTV frame from " + cameraName + " in " + room.getName() + ".",
                decisionNote
        );

        return securityEventService.process(new ProcessCommand(
                eventType,
                room,
                person,
                visit,
                authorization,
                personContext,
                EventSource.VISION,
                request.detectionConfidence(),
                true,
                false,
                description,
                currentUserService.require(),
                camera,
                null
        ));
    }

    private Camera resolveCamera(Room room, Long cameraId) {
        if (cameraId != null) {
            Camera camera = cameras.findById(cameraId)
                    .orElseThrow(() -> new ResourceNotFoundException("Camera not found"));
            if (!camera.getRoom().getId().equals(room.getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Camera does not belong to the selected room");
            }
            if (!camera.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, "Camera is offline");
            }
            return camera;
        }
        return cameras.findByRoomIdOrderByNameAsc(room.getId()).stream()
                .filter(Camera::isActive)
                .findFirst()
                .orElse(null);
    }

    private Credential firstKnownCredential(List<String> qrCodes) {
        if (qrCodes == null) {
            return null;
        }
        for (String code : qrCodes) {
            if (code == null || code.isBlank()) {
                continue;
            }
            Credential credential = credentials.findByToken(code.trim()).orElse(null);
            if (credential != null) {
                return credential;
            }
        }
        return null;
    }

    private static boolean isDangerous(VisionIngestRequest request) {
        if (request.recommendedEventType() == EventType.DANGEROUS_OBJECT) {
            return true;
        }
        if (request.detections() == null) {
            return false;
        }
        for (DetectionNote detection : request.detections()) {
            if (detection != null && detection.risk() != null && "HIGH".equalsIgnoreCase(detection.risk())) {
                return true;
            }
        }
        return false;
    }

    private static String join(String... parts) {
        List<String> kept = new ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                kept.add(part.trim());
            }
        }
        return String.join(" ", kept);
    }
}
