package com.sentineltwin.controller;

import com.sentineltwin.dto.IncidentDtos.IncidentDetail;
import com.sentineltwin.dto.IncidentDtos.IncidentSummary;
import com.sentineltwin.dto.IncidentDtos.StatusNoteRequest;
import com.sentineltwin.enums.IncidentStatus;
import com.sentineltwin.enums.ThreatCategory;
import com.sentineltwin.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    public List<IncidentSummary> list(
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) ThreatCategory category) {
        return incidentService.list(status, category);
    }

    @GetMapping("/{id}")
    public IncidentDetail get(@PathVariable Long id) {
        return incidentService.get(id);
    }

    @PostMapping("/{id}/acknowledge")
    public IncidentDetail acknowledge(@PathVariable Long id, @Valid @RequestBody(required = false) StatusNoteRequest request) {
        return incidentService.acknowledge(id, request);
    }

    @PostMapping("/{id}/resolve")
    public IncidentDetail resolve(@PathVariable Long id, @Valid @RequestBody(required = false) StatusNoteRequest request) {
        return incidentService.resolve(id, request);
    }
}
