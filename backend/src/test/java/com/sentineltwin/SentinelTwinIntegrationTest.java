package com.sentineltwin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentineltwin.dto.AccessDtos.AccessCheckRequest;
import com.sentineltwin.dto.AuthDtos.LoginRequest;
import com.sentineltwin.dto.IncidentDtos.StatusNoteRequest;
import com.sentineltwin.dto.TelemetryDtos.DetectionNote;
import com.sentineltwin.dto.TelemetryDtos.SensorTriggerRequest;
import com.sentineltwin.dto.TelemetryDtos.VisionIngestRequest;
import com.sentineltwin.dto.VisitorDtos.RegisterVisitorRequest;
import com.sentineltwin.enums.EventType;
import com.sentineltwin.enums.VisitPurpose;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SentinelTwinIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void healthAndAuthWorkflowWorks() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        String officerToken = login("officer", "Officer@123");
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SECURITY_OFFICER"));
    }

    @Test
    void rahulAuthorizedAndShyamUnauthorizedWithRoleEnforcement() throws Exception {
        String officerToken = login("officer", "Officer@123");
        String receptionistToken = login("receptionist", "Reception@123");

        // Fetch rooms to resolve General Ward and ICU IDs
        MvcResult roomsResult = mockMvc.perform(get("/api/rooms")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode rooms = objectMapper.readTree(roomsResult.getResponse().getContentAsString());
        long generalWardId = -1;
        long icuId = -1;
        for (JsonNode room : rooms) {
            if ("GENERAL_WARD".equals(room.get("code").asText())) {
                generalWardId = room.get("id").asLong();
            } else if ("ICU".equals(room.get("code").asText())) {
                icuId = room.get("id").asLong();
            }
        }
        assertThat(generalWardId).isPositive();
        assertThat(icuId).isPositive();

        // Receptionist cannot trigger access control check
        mockMvc.perform(post("/api/access/check")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AccessCheckRequest(null, null, "ST-RAHUL-2026", generalWardId))))
                .andExpect(status().isForbidden());

        // Rahul is authorized for General Ward
        mockMvc.perform(post("/api/access/check")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AccessCheckRequest(null, null, "ST-RAHUL-2026", generalWardId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ACCESS_GRANTED"))
                .andExpect(jsonPath("$.personName").value("Rahul Sharma"));

        // Shyam is unauthorized (revoked credential) and opens an incident in ICU
        MvcResult deniedResult = mockMvc.perform(post("/api/access/check")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AccessCheckRequest(null, null, "ST-SHYAM-2026", icuId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.reasonCode").value("CREDENTIAL_REVOKED"))
                .andExpect(jsonPath("$.incidentId").isNumber())
                .andReturn();

        long incidentId = objectMapper.readTree(deniedResult.getResponse().getContentAsString()).get("incidentId").asLong();

        // Officer acknowledges and resolves incident
        mockMvc.perform(post("/api/incidents/" + incidentId + "/acknowledge")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StatusNoteRequest("Officer responding to ICU gate"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incident.status").value("ACKNOWLEDGED"));

        mockMvc.perform(post("/api/incidents/" + incidentId + "/resolve")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StatusNoteRequest("Visitor escorted out"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incident.status").value("RESOLVED"));

        // Receptionist registers a new visitor and gets a QR credential token
        Instant now = Instant.now();
        RegisterVisitorRequest registerReq = new RegisterVisitorRequest(
                "Ananya Patel",
                "+91-98111-22334",
                "ananya.patel@example.com",
                VisitPurpose.CONSULTATION,
                generalWardId,
                now.minus(Duration.ofMinutes(5)),
                now.plus(Duration.ofHours(4)),
                List.of(),
                "Dr. Rao",
                "Consultation pass"
        );
        mockMvc.perform(post("/api/visits")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.credentialToken").isNotEmpty())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void cameraIngestAndSensorTriggerReachAtpe() throws Exception {
        String officerToken = login("officer", "Officer@123");
        String receptionistToken = login("receptionist", "Reception@123");

        MvcResult roomsResult = mockMvc.perform(get("/api/rooms")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode rooms = objectMapper.readTree(roomsResult.getResponse().getContentAsString());
        long generalWardId = roomId(rooms, "GENERAL_WARD");
        long icuId = roomId(rooms, "ICU");

        JsonNode ward = roomDetail(officerToken, generalWardId);
        JsonNode icu = roomDetail(officerToken, icuId);
        long cameraId = ward.get("cameras").get(0).get("id").asLong();
        long smokeId = sensorId(icu, "SMOKE");

        mockMvc.perform(post("/api/vision/ingest")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/vision/ingest")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VisionIngestRequest(
                                generalWardId,
                                cameraId,
                                EventType.AUTHORIZED_ENTRY,
                                0.93,
                                List.of("ST-RAHUL-2026"),
                                List.of(new DetectionNote("person", 0.9, "LOW")),
                                "CCTV decoded Rahul Sharma pass"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("VISION"))
                .andExpect(jsonPath("$.eventType").value("AUTHORIZED_ENTRY"))
                .andExpect(jsonPath("$.personName").value("Rahul Sharma"))
                .andExpect(jsonPath("$.authorizationStatus").value("AUTHORIZED"));

        mockMvc.perform(post("/api/sensors/" + smokeId + "/trigger")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SensorTriggerRequest("0.4"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/sensors/" + smokeId + "/trigger")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SensorTriggerRequest("optical density 0.41"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("SENSOR"))
                .andExpect(jsonPath("$.eventType").value("FIRE_ALARM"))
                .andExpect(jsonPath("$.roomId").value(icuId));
    }

    private static long roomId(JsonNode rooms, String code) {
        for (JsonNode room : rooms) {
            if (code.equals(room.get("code").asText())) {
                return room.get("id").asLong();
            }
        }
        throw new IllegalStateException("Missing room " + code);
    }

    private JsonNode roomDetail(String token, long roomId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/rooms/" + roomId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private static long sensorId(JsonNode room, String type) {
        for (JsonNode sensor : room.get("sensors")) {
            if (type.equals(sensor.get("sensorType").asText())) {
                return sensor.get("id").asLong();
            }
        }
        throw new IllegalStateException("Missing sensor " + type);
    }
}
