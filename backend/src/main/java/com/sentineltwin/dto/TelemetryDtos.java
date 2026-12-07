package com.sentineltwin.dto;

import com.sentineltwin.enums.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class TelemetryDtos {
    private TelemetryDtos() {
    }

    public record DetectionNote(
            @Size(max = 80) String label,
            @DecimalMin("0.0") @DecimalMax("1.0") Double confidence,
            @Size(max = 16) String risk
    ) {
    }

    public record VisionIngestRequest(
            @NotNull Long roomId,
            Long cameraId,
            EventType recommendedEventType,
            @DecimalMin("0.0") @DecimalMax("1.0") Double detectionConfidence,
            @Size(max = 8) List<@Size(max = 120) String> qrCodes,
            @Valid @Size(max = 20) List<DetectionNote> detections,
            @Size(max = 500) String summary
    ) {
    }

    public record SensorTriggerRequest(
            @Size(max = 200) String reading
    ) {
    }
}
