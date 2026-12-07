package com.sentineltwin.service;

import com.sentineltwin.dto.AlertDtos.AlertResponse;
import com.sentineltwin.entity.Alert;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.AlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AlertService {

    private final AlertRepository alerts;

    public AlertService(AlertRepository alerts) {
        this.alerts = alerts;
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> list() {
        return alerts.findTop30ByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AlertResponse markRead(Long id) {
        Alert alert = alerts.findById(id).orElseThrow(() -> new ResourceNotFoundException("Alert not found"));
        alert.setReadFlag(true);
        return toResponse(alert);
    }

    private AlertResponse toResponse(Alert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getIncident().getId(),
                alert.getRoom().getId(),
                alert.getRoom().getName(),
                alert.getTitle(),
                alert.getMessage(),
                alert.getSeverity().name(),
                alert.isReadFlag(),
                alert.getCreatedAt()
        );
    }
}
