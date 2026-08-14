package com.lifesci360.dto;

import com.lifesci360.constant.LabResultStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Laboratory test result data transfer object")
public class LabResultDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated lab result business ID", example = "RES-0001")
    private String resultId;

    @NotBlank(message = "Sample ID is required")
    @Schema(description = "Business ID of the sample being tested", example = "SAMP-0001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sampleId;

    @NotBlank(message = "Test type is required")
    @Schema(description = "Name or code of the laboratory test performed. Only one result per test type is allowed per sample — adding a duplicate test type for the same sample is rejected.",
            example = "COMPLETE_BLOOD_COUNT",
            allowableValues = {"COMPLETE_BLOOD_COUNT", "METABOLIC_PANEL", "LIPID_PANEL", "LIVER_FUNCTION", "RENAL_FUNCTION", "URINALYSIS", "PCR", "ELISA", "OTHER"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String testType;

    @NotBlank(message = "Result value is required")
    @Size(max = 100, message = "Result value must be at most 100 characters")
    @Schema(description = "Measured result value with units", example = "12.5 g/dL", requiredMode = Schema.RequiredMode.REQUIRED)
    private String resultValue;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Timestamp the result was recorded — always server-set to the current date/time, cannot be supplied by the client", example = "2026-07-25T14:30:00")
    private LocalDateTime resultDate;

    @Schema(description = "Review workflow status of the result", example = "PENDING")
    private LabResultStatus status;

    @NotNull(message = "Severity is required")
    @Schema(description = "Severity level of the laboratory result", example = "NORMAL",
            allowableValues = {"NORMAL", "ABNORMAL", "CRITICAL"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private com.lifesci360.constant.Severity severity;

    @Size(max = 1000, message = "Remarks must be at most 1000 characters")
    @Schema(description = "Reviewer comments or clinical remarks", example = "Values within expected range for Phase II cohort")
    private String remarks;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the scientist who created the protocol this lab result belongs to", example = "sci_0001")
    private String protocolCreatedBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the lab technician or user who recorded this lab result", example = "ananya.joshi")
    private String recordedBy;
}