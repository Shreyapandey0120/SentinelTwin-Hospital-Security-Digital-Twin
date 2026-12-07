package com.sentineltwin.service;

import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.TelemetryDtos.SensorTriggerRequest;
import com.sentineltwin.entity.Sensor;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventSource;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;
import com.sentineltwin.enums.SensorType;
import com.sentineltwin.exception.ApiException;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.SensorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SensorTelemetryService {

    private final SensorRepository sensors;
    private final SecurityEventService securityEventService;
    private final CurrentUserService currentUserService;

    public SensorTelemetryService(SensorRepository sensors,
                                  SecurityEventService securityEventService,
                                  CurrentUserService currentUserService) {
        this.sensors = sensors;
        this.securityEventService = securityEventService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ProcessedEventResponse trigger(Long sensorId, SensorTriggerRequest request) {
        Sensor sensor = sensors.findById(sensorId)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor not found"));
        if (!sensor.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "Sensor is offline");
        }

        EventType eventType;
        AuthorizationContext authorization;
        PersonContext personContext;
        String meaning;
        if (sensor.getSensorType() == SensorType.SMOKE) {
            eventType = EventType.FIRE_ALARM;
            authorization = AuthorizationContext.NOT_APPLICABLE;
            personContext = PersonContext.NONE;
            meaning = "Smoke sensor triggered. This score uses the configured fire-alarm severity and does not judge a person.";
        } else if (sensor.getSensorType() == SensorType.DOOR) {
            eventType = EventType.SUSPICIOUS_ACTIVITY;
            authorization = AuthorizationContext.UNKNOWN;
            personContext = PersonContext.UNKNOWN;
            meaning = "Door contact opened without a matching access check.";
        } else {
            eventType = EventType.SUSPICIOUS_ACTIVITY;
            authorization = AuthorizationContext.UNKNOWN;
            personContext = PersonContext.UNKNOWN;
            meaning = "Motion sensor reported activity.";
        }

        String reading = request == null || request.reading() == null ? "" : request.reading().trim();
        String description = reading.isBlank() ? meaning : meaning + " Reading: " + reading + ".";

        return securityEventService.process(new ProcessCommand(
                eventType,
                sensor.getRoom(),
                null,
                null,
                authorization,
                personContext,
                EventSource.SENSOR,
                1.0,
                false,
                true,
                description,
                currentUserService.require(),
                null,
                sensor
        ));
    }
}
