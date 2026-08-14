package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Request body to obtain a new access token using an unexpired refresh token")
public class TokenRefreshRequest {

    @NotBlank(message = "Refresh token is required")
    @Schema(description = "The refresh token received from a previous login or token refresh", example = "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4=", requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;
}
