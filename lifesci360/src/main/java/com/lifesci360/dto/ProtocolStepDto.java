package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "A structured workflow step within a clinical protocol")
public class ProtocolStepDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated step business ID", example = "STEP-0001")
    private String stepId;

    @NotNull(message = "Step number is required")
    @Min(value = 1, message = "Step number must be at least 1")
    @Schema(description = "Sequential order number of the step within the protocol", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer stepNumber;

    @NotBlank(message = "Visit name is required")
    @Size(max = 150, message = "Visit name must be at most 150 characters")
    @Schema(description = "Name/label of the visit associated with this step", example = "Baseline Screening Visit", requiredMode = Schema.RequiredMode.REQUIRED)
    private String visitName;

    @NotNull(message = "Day number is required")
    @Min(value = 0, message = "Day number cannot be negative")
    @Schema(description = "Study day number when this step occurs (Day 0 = enrollment)", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer dayNumber;

    @Size(max = 1000, message = "Description must be at most 1000 characters")
    @Schema(description = "Detailed description of activities at this step", example = "Physical examination, vital signs, blood draw for baseline CBC and metabolic panel")
    private String description;

    @Schema(description = "Whether a laboratory test is required at this step", example = "true")
    private Boolean testRequired;

    @Size(max = 200, message = "Test name must be at most 200 characters")
    @Schema(description = "Name of the laboratory test required (e.g. CBC, Lipid Panel)", example = "CBC, Lipid Panel")
    private String testName;

    @Schema(description = "Type of biospecimen required at this step", example = "BLOOD",
            allowableValues = {"BLOOD", "URINE", "TISSUE", "SALIVA", "CSF", "PLASMA", "SERUM", "OTHER"})
    private String sampleType;

    @Size(max = 1000, message = "Criteria must be at most 1000 characters")
    @Schema(description = "Clinical criteria or eligibility notes specific to this step", example = "Patient must fast for at least 8 hours before this visit")
    private String criteria;
}
