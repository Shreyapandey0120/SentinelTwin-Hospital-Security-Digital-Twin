package com.sentineltwin.controller;

import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.TelemetryDtos.SensorTriggerRequest;
import com.sentineltwin.service.SensorTelemetryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sensors")
public class SensorController {

    private final SensorTelemetryService sensorTelemetryService;

    public SensorController(SensorTelemetryService sensorTelemetryService) {
        this.sensorTelemetryService = sensorTelemetryService;
    }

    @PostMapping("/{id}/trigger")
    public ProcessedEventResponse trigger(@PathVariable Long id,
                                          @Valid @RequestBody(required = false) SensorTriggerRequest request) {
        return sensorTelemetryService.trigger(id, request);
    }
}
