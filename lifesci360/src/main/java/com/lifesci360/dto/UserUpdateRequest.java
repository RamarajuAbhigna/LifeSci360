package com.lifesci360.dto;

import com.lifesci360.constant.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "Request body to update an existing user's profile (Admin only). Note: email and roleName are immutable after creation and are ignored if included. assignedHomeSiteId can be updated by Admin.")
public class UserUpdateRequest {

    @Schema(description = "[Immutable — ignored after creation] Email address (cannot be changed)", example = "alice.johnson@lifesci360.com", accessMode = Schema.AccessMode.READ_ONLY)
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone number must be a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9.")
    @Schema(description = "Updated phone number (10-digit Indian mobile number starting with 6, 7, 8, or 9)", example = "9876543210", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phoneNumber;

    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name must be less than 50 characters")
    @Schema(description = "Updated first name", example = "Alice", requiredMode = Schema.RequiredMode.REQUIRED)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name must be less than 50 characters")
    @Schema(description = "Updated last name", example = "Johnson", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lastName;

    @NotNull(message = "Status is required")
    @Schema(description = "Account status to set for the user", example = "ACTIVE", requiredMode = Schema.RequiredMode.REQUIRED)
    private UserStatus status;

    @Schema(description = "Assigned home site ID (editable by Admin)", example = "STE-0001")
    private String assignedHomeSiteId;

    @Schema(description = "[Immutable — ignored after creation] Role name (cannot be changed)", example = "ROLE_INVESTIGATOR", accessMode = Schema.AccessMode.READ_ONLY)
    private String roleName;
}
