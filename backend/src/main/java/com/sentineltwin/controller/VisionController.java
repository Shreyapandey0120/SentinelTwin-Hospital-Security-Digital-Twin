package com.sentineltwin.controller;

import com.sentineltwin.dto.EventDtos.ProcessedEventResponse;
import com.sentineltwin.dto.TelemetryDtos.VisionIngestRequest;
import com.sentineltwin.service.VisionIngestService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vision")
public class VisionController {

    private final VisionIngestService visionIngestService;

    public VisionController(VisionIngestService visionIngestService) {
        this.visionIngestService = visionIngestService;
    }

    @PostMapping("/ingest")
    public ProcessedEventResponse ingest(@Valid @RequestBody VisionIngestRequest request) {
        return visionIngestService.ingest(request);
    }
}
