package com.sentineltwin.dto;

import com.sentineltwin.enums.VisitPurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class VisitorDtos {
    private VisitorDtos() {
    }

    public record RegisterVisitorRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 40) String phone,
            @Email @Size(max = 160) String email,
            @NotNull VisitPurpose purpose,
            @NotNull Long destinationRoomId,
            @NotNull Instant startsAt,
            @NotNull Instant expiresAt,
            List<Long> additionalRoomIds,
            @Size(max = 120) String hostName,
            @Size(max = 500) String notes
    ) {
    }

    public record PermissionResponse(Long roomId, String roomName, String roomCode, boolean granted, Instant validFrom, Instant validUntil) {
    }

    public record VisitResponse(
            Long id,
            Long personId,
            String visitorName,
            String phone,
            String email,
            String purpose,
            Long destinationRoomId,
            String destinationRoomName,
            String hostName,
            String status,
            Instant startsAt,
            Instant expiresAt,
            String notes,
            String credentialToken,
            String credentialStatus,
            Instant credentialExpiresAt,
            List<PermissionResponse> permissions,
            Instant createdAt
    ) {
    }
}
