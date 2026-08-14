package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Request to initiate the forgot password flow — triggers an OTP to the provided email")
public class ForgotPasswordRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Schema(description = "Registered email address to send OTP to", example = "scientist.one@lifesci360.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
}
