package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "New user registration request body (Admin only). Temporary password will be auto-generated if not provided.")
public class RegisterRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Schema(description = "Unique username for the new user", example = "sci_0001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email must be less than 100 characters")
    @Schema(description = "Email address of the new user", example = "scientist.one@lifesci360.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    // @Schema(description = "Optional password. If not provided, a temporary
    // password will be auto-generated and returned.", example = "TempPass@2025")
    // private String password;

    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name must be less than 50 characters")
    @Schema(description = "First name of the user", example = "Alice", requiredMode = Schema.RequiredMode.REQUIRED)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name must be less than 50 characters")
    @Schema(description = "Last name of the user", example = "Johnson", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lastName;

    @NotBlank(message = "Role name is required")
    @Schema(description = "Role to assign to the new user", example = "ROLE_RESEARCH_SCIENTIST", allowableValues = {
            "ROLE_ADMIN", "ROLE_CLINICAL_TRIAL_MANAGER", "ROLE_RESEARCH_SCIENTIST",
            "ROLE_INVESTIGATOR", "ROLE_LAB_TECHNICIAN", "ROLE_DATA_MANAGER", "ROLE_REGULATORY_OFFICER"
    }, requiredMode = Schema.RequiredMode.REQUIRED)
    private String roleName;
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone number must be a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9.")
    @Schema(description = "Contact phone number of the user (10-digit Indian mobile number starting with 6, 7, 8, or 9)", example = "9876543210", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phoneNumber;
    @Schema(description = "Site ID to assign as home site (required for INVESTIGATOR and LAB_TECHNICIAN roles)", example = "SITE-0001")
    private String assignedHomeSiteId;
}
