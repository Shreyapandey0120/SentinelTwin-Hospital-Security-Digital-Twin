package com.sentineltwin.controller;

import com.sentineltwin.dto.DashboardDtos.DashboardSummary;
import com.sentineltwin.dto.HospitalDtos.HospitalResponse;
import com.sentineltwin.dto.HospitalDtos.RoomDetail;
import com.sentineltwin.dto.HospitalDtos.RoomSummary;
import com.sentineltwin.service.DashboardService;
import com.sentineltwin.service.HospitalQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class HospitalController {

    private final HospitalQueryService hospitalQueryService;
    private final DashboardService dashboardService;

    public HospitalController(HospitalQueryService hospitalQueryService, DashboardService dashboardService) {
        this.hospitalQueryService = hospitalQueryService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/hospital")
    public HospitalResponse hospital() {
        return hospitalQueryService.getHospital();
    }

    @GetMapping("/rooms")
    public List<RoomSummary> rooms() {
        return hospitalQueryService.listRooms();
    }

    @GetMapping("/rooms/{id}")
    public RoomDetail room(@PathVariable Long id) {
        return hospitalQueryService.getRoom(id);
    }

    @GetMapping("/dashboard")
    public DashboardSummary dashboard() {
        return dashboardService.summary();
    }
}
