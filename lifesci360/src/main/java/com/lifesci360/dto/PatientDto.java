package com.lifesci360.dto;

import com.lifesci360.constant.PatientStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Patient registration and enrollment data transfer object")
public class PatientDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated patient business ID", example = "SUBJ-0001")
    private String patientId;

    @NotBlank(message = "Patient name is required")
    @Size(max = 100, message = "Patient name must be at most 100 characters")
    @Schema(description = "Full name of the patient", example = "Jane Doe", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotNull(message = "Date of birth is required")
    @jakarta.validation.constraints.Past(message = "Date of birth must be a past date")
    @Schema(description = "Date of birth in ISO format (YYYY-MM-DD) (must be in the past)", example = "1985-04-20", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    @Schema(description = "Patient gender", example = "FEMALE", allowableValues = {"MALE", "FEMALE", "OTHER"}, requiredMode = Schema.RequiredMode.REQUIRED)
    private String gender;

    @Schema(description = "Patient contact address", example = "123 Health Street, Medical City, MC 45678")
    @Size(max = 255, message = "Contact info must be at most 255 characters")
    private String contactInfo;    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone number must be a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9.")
    @Schema(description = "Patient phone number (10-digit Indian mobile number starting with 6, 7, 8, or 9)", example = "9876543210", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phoneNumber;
    @Schema(description = "Enrollment status of the patient", example = "SCREENING")
    private PatientStatus enrollmentStatus;

    @Schema(description = "ID of the assigned protocol", example = "PROT-0001")
    private String protocolId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Protocol title (populated from server)", example = "Phase II Oncology Trial")
    private String protocolTitle;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the user who enrolled the patient", example = "inv_0001")
    private String enrolledBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Date the patient was enrolled", example = "2025-06-01")
    private LocalDate enrolledDate;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Record creation timestamp (server-generated)", example = "2025-06-01T08:00:00")
    private LocalDateTime createdAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "List of visits scheduled or completed by the patient")
    private java.util.List<VisitDto> visits;
}
