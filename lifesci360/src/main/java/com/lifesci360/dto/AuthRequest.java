package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Authentication credentials. Accepts username or email in the 'username' field.")
public class AuthRequest {

    @NotBlank(message = "Username is required")
    @Schema(description = "Username or email address of the user", example = "john.doe@lifesci360.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank(message = "Password is required")
    @Schema(description = "User password", example = "SecurePass@123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}
