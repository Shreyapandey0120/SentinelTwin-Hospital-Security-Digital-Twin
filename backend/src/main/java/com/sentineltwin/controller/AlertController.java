package com.sentineltwin.controller;

import com.sentineltwin.dto.AlertDtos.AlertResponse;
import com.sentineltwin.service.AlertService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public List<AlertResponse> list() {
        return alertService.list();
    }

    @PostMapping("/{id}/read")
    public AlertResponse markRead(@PathVariable Long id) {
        return alertService.markRead(id);
    }
}
