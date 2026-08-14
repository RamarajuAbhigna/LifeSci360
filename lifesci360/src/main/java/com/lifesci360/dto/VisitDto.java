package com.lifesci360.dto;

import com.lifesci360.constant.VisitStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Visit scheduling and attendance tracking data transfer object")
public class VisitDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated visit business ID", example = "VIS-0001")
    private String visitId;

    @NotNull(message = "Patient ID is required")
    @Schema(description = "Business ID of the patient for this visit", example = "SUBJ-0001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String patientId;

    @Schema(description = "Business ID of the associated protocol", example = "PROT-0001")
    private String protocolId;

    @NotBlank(message = "Visit name is required")
    @Size(max = 150, message = "Visit name must be at most 150 characters")
    @Schema(description = "Name or label of the visit (e.g., Screening Visit, Week 4 Follow-Up)", example = "Baseline Screening Visit", requiredMode = Schema.RequiredMode.REQUIRED)
    private String visitName;

    @NotNull(message = "Visit date is required")
    @Schema(description = "Scheduled or actual date of the visit", example = "2025-07-15", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate visitDate;

    @Schema(description = "Visit status", example = "SCHEDULED")
    private VisitStatus status;

    @Size(max = 1000, message = "Notes must be at most 1000 characters")
    @Schema(description = "Additional notes or observations for the visit", example = "Patient showed mild symptoms; vitals within range")
    private String notes;
}
