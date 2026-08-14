package com.lifesci360.dto;

import com.lifesci360.validation.PasswordPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "Request body for changing the authenticated user's password")
public class ChangePasswordRequest {

    @NotBlank(message = "Old password is required")
    @Schema(description = "The user's current password", example = "OldPass@2024", requiredMode = Schema.RequiredMode.REQUIRED)
    private String oldPassword;

    @NotBlank(message = "New password is required")
    @Size(min = 8, max = 100, message = "New password must be between 8 and 100 characters long")
    @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    @Schema(description = "The desired new password. " + PasswordPolicy.MESSAGE, example = "NewSecure@Pass25", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}
