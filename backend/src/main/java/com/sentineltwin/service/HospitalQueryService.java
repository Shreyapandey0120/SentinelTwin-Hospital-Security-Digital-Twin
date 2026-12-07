package com.sentineltwin.service;

import com.sentineltwin.dto.HospitalDtos.CameraResponse;
import com.sentineltwin.dto.HospitalDtos.FloorResponse;
import com.sentineltwin.dto.HospitalDtos.HospitalResponse;
import com.sentineltwin.dto.HospitalDtos.RoomDetail;
import com.sentineltwin.dto.HospitalDtos.RoomSummary;
import com.sentineltwin.dto.HospitalDtos.SensorResponse;
import com.sentineltwin.entity.Hospital;
import com.sentineltwin.entity.Room;
import com.sentineltwin.exception.ResourceNotFoundException;
import com.sentineltwin.repository.CameraRepository;
import com.sentineltwin.repository.FloorRepository;
import com.sentineltwin.repository.HospitalRepository;
import com.sentineltwin.repository.IncidentRepository;
import com.sentineltwin.repository.RoomRepository;
import com.sentineltwin.repository.SensorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class HospitalQueryService {

    private final HospitalRepository hospitals;
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final CameraRepository cameras;
    private final SensorRepository sensors;
    private final IncidentRepository incidents;

    public HospitalQueryService(HospitalRepository hospitals,
                                FloorRepository floors,
                                RoomRepository rooms,
                                CameraRepository cameras,
                                SensorRepository sensors,
                                IncidentRepository incidents) {
        this.hospitals = hospitals;
        this.floors = floors;
        this.rooms = rooms;
        this.cameras = cameras;
        this.sensors = sensors;
        this.incidents = incidents;
    }

    public HospitalResponse getHospital() {
        Hospital hospital = hospitals.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No hospital is configured"));
        List<FloorResponse> floorResponses = floors.findByHospitalIdOrderByLevelNumberAsc(hospital.getId()).stream()
                .map(floor -> new FloorResponse(
                        floor.getId(),
                        floor.getName(),
                        floor.getLevelNumber(),
                        rooms.findByFloorIdOrderByNameAsc(floor.getId()).stream().map(this::toSummary).toList()
                ))
                .toList();
        return new HospitalResponse(hospital.getId(), hospital.getName(), hospital.getCode(), hospital.getAddress(), floorResponses);
    }

    public List<RoomSummary> listRooms() {
        return rooms.findAllByOrderByNameAsc().stream().map(this::toSummary).toList();
    }

    public Room requireRoom(Long id) {
        return rooms.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }

    public RoomDetail getRoom(Long id) {
        Room room = requireRoom(id);
        return new RoomDetail(
                toSummary(room),
                cameras.findByRoomIdOrderByNameAsc(id).stream()
                        .map(camera -> new CameraResponse(camera.getId(), camera.getName(), camera.getLocationNote(), camera.isActive()))
                        .toList(),
                sensors.findByRoomIdOrderByNameAsc(id).stream()
                        .map(sensor -> new SensorResponse(sensor.getId(), sensor.getName(), sensor.getSensorType().name(), sensor.isActive()))
                        .toList()
        );
    }

    public RoomSummary toSummary(Room room) {
        long open = incidents.countByRoomAndStatusIn(room, RoomStateService.OPEN_STATUSES);
        return new RoomSummary(
                room.getId(),
                room.getCode(),
                room.getName(),
                room.getRoomType().name(),
                room.getFloor().getId(),
                room.getFloor().getName(),
                room.getFloor().getLevelNumber(),
                room.getSensitivityLevel().name(),
                room.getOccupancyStatus().name(),
                room.getSecurityStatus().name(),
                room.isRestricted(),
                room.getLayoutX(),
                room.getLayoutZ(),
                room.getLayoutWidth(),
                room.getLayoutDepth(),
                open
        );
    }
}
