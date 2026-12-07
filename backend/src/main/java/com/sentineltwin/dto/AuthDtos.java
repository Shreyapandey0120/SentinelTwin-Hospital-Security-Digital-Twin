package com.sentineltwin.dto;

import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {
    }

    public record LoginResponse(String token, String username, String fullName, String role) {
    }

    public record UserResponse(String username, String fullName, String role) {
    }
}
