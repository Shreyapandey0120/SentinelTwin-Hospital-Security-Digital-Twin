package com.sentineltwin.service;

import com.sentineltwin.entity.Camera;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.Sensor;
import com.sentineltwin.entity.UserAccount;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventSource;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;

public record ProcessCommand(
        EventType eventType,
        Room room,
        Person person,
        Visit visit,
        AuthorizationContext authorization,
        PersonContext personContext,
        EventSource source,
        Double detectionConfidence,
        boolean cameraEvidence,
        boolean sensorEvidence,
        String description,
        UserAccount actor,
        Camera camera,
        Sensor sensor
) {
}
