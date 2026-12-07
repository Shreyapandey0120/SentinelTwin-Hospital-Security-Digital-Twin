package com.sentineltwin.controller;

import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.EventDtos.SecurityEventResponse;
import com.sentineltwin.dto.EventDtos.SimulateEventRequest;
import com.sentineltwin.service.SecurityEventService;
import com.sentineltwin.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final SimulationService simulationService;
    private final SecurityEventService securityEventService;

    public EventController(SimulationService simulationService, SecurityEventService securityEventService) {
        this.simulationService = simulationService;
        this.securityEventService = securityEventService;
    }

    @GetMapping
    public List<SecurityEventResponse> recent() {
        return securityEventService.recent();
    }

    @PostMapping("/simulate")
    public ProcessedEventResponse simulate(@Valid @RequestBody SimulateEventRequest request) {
        return simulationService.simulate(request);
    }
}
