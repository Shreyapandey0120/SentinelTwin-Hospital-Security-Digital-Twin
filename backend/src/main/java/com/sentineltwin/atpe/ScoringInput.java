package com.sentineltwin.atpe;

import com.sentineltwin.enums.AuthorizationContext;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.PersonContext;
import com.sentineltwin.enums.SensitivityLevel;

public record ScoringInput(
        SensitivityLevel sensitivity,
        AuthorizationContext authorization,
        EventType eventType,
        PersonContext personContext,
        double detectionConfidence,
        boolean cameraEvidence,
        boolean sensorEvidence,
        int corroboratingEvents
) {
}
