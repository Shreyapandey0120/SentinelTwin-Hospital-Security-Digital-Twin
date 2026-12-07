package com.sentineltwin.dto;

import java.util.List;

public final class HospitalDtos {
    private HospitalDtos() {
    }

    public record HospitalResponse(Long id, String name, String code, String address, List<FloorResponse> floors) {
    }

    public record FloorResponse(Long id, String name, int levelNumber, List<RoomSummary> rooms) {
    }

    public record RoomSummary(
            Long id,
            String code,
            String name,
            String roomType,
            Long floorId,
            String floorName,
            int levelNumber,
            String sensitivityLevel,
            String occupancyStatus,
            String securityStatus,
            boolean restricted,
            double layoutX,
            double layoutZ,
            double layoutWidth,
            double layoutDepth,
            long openIncidents
    ) {
    }

    public record CameraResponse(Long id, String name, String locationNote, boolean active) {
    }

    public record SensorResponse(Long id, String name, String sensorType, boolean active) {
    }

    public record RoomDetail(RoomSummary room, List<CameraResponse> cameras, List<SensorResponse> sensors) {
    }
}
