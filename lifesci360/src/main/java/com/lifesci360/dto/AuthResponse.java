package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "JWT authentication response containing access and refresh tokens")
public class AuthResponse {

    @Schema(description = "JWT access token for API authorization", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJqb2huLmRvZSIsImlhdCI6MTY4MDAwMDAwMH0.abc123")
    private String token;

    @Schema(description = "Token type — always 'Bearer'", example = "Bearer")
    private String tokenType = "Bearer";

    @Schema(description = "Refresh token used to obtain a new access token", example = "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4=")
    private String refreshToken;

    @Schema(description = "Username of the authenticated user", example = "john.doe")
    private String username;

    @Schema(description = "Email address of the authenticated user", example = "john.doe@lifesci360.com")
    private String email;

    @Schema(description = "Assigned role of the authenticated user", example = "ROLE_RESEARCH_SCIENTIST")
    private String role;

    public AuthResponse(String token, String refreshToken, String username, String email, String role) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.username = username;
        this.email = email;
        this.role = role;
    }
}
