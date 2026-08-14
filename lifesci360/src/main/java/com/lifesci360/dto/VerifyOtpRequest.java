package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Request body to verify an OTP sent to the user's email address")
public class VerifyOtpRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Schema(description = "Email address the OTP was sent to", example = "scientist.one@lifesci360.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @NotBlank(message = "OTP is required")
    @Schema(description = "6-digit OTP received via email", example = "482917", requiredMode = Schema.RequiredMode.REQUIRED)
    private String otp;
}
