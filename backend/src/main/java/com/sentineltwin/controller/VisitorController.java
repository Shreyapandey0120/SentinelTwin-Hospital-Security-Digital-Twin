package com.sentineltwin.controller;

import com.sentineltwin.dto.VisitorDtos.RegisterVisitorRequest;
import com.sentineltwin.dto.VisitorDtos.VisitResponse;
import com.sentineltwin.enums.VisitStatus;
import com.sentineltwin.service.VisitorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/visits")
public class VisitorController {

    private final VisitorService visitorService;

    public VisitorController(VisitorService visitorService) {
        this.visitorService = visitorService;
    }

    @PostMapping
    public ResponseEntity<VisitResponse> register(@Valid @RequestBody RegisterVisitorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(visitorService.register(request));
    }

    @GetMapping
    public List<VisitResponse> list(@RequestParam(required = false) VisitStatus status) {
        return visitorService.list(status);
    }

    @GetMapping("/{id}")
    public VisitResponse get(@PathVariable Long id) {
        return visitorService.get(id);
    }

    @PostMapping("/{id}/revoke")
    public VisitResponse revoke(@PathVariable Long id) {
        return visitorService.revoke(id);
    }
}
