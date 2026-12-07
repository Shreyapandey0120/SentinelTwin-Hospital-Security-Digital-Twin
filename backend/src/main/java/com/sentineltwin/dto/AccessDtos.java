package com.sentineltwin.dto;

import com.sentineltwin.atpe.ScoreFactor;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class AccessDtos {
    private AccessDtos() {
    }

    public record AccessCheckRequest(
            Long visitId,
            Long personId,
            String credentialToken,
            @NotNull Long roomId
    ) {
    }

    public record AccessDecisionResponse(
            String decision,
            String reasonCode,
            String message,
            Long roomId,
            String roomName,
            String roomSecurityStatus,
            Long personId,
            String personName,
            Long visitId,
            Long securityEventId,
            Long incidentId,
            Integer threatScore,
            String threatCategory,
            String explanation,
            List<ScoreFactor> factors
    ) {
    }
}
