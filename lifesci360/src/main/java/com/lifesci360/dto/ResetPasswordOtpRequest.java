package com.lifesci360.dto;

import com.lifesci360.validation.PasswordPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "Request body to reset the user's password using a verified OTP")
public class ResetPasswordOtpRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Schema(description = "Email address associated with the account", example = "scientist.one@lifesci360.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @NotBlank(message = "OTP is required")
    @Schema(description = "The OTP received via email (must be previously verified)", example = "482917", requiredMode = Schema.RequiredMode.REQUIRED)
    private String otp;

    @NotBlank(message = "New password is required")
    @Size(min = 8, max = 100, message = "New password must be between 8 and 100 characters long")
    @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    @Schema(description = "The new password to set. " + PasswordPolicy.MESSAGE, example = "NewSecure@Pass25", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}
