package com.recruitment.candidateportal.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class AuthResponse {
    private Long userId;
    private String username;
    private String accessToken;
    private String tokenType;
    private Instant expiresAt;
}
