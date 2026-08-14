package com.lifesci360.dto;

import com.lifesci360.constant.SampleStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Biospecimen sample registration data transfer object")
public class SampleDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated sample business ID", example = "SAMP-0001")
    private String sampleId;

    @NotNull(message = "Protocol ID is required")
    @Schema(description = "Business ID of the associated protocol", example = "PROT-0001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String protocolId;

    @NotNull(message = "Patient ID is required")
    @Schema(description = "Business ID of the patient the sample was collected from", example = "SUBJ-0001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String patientId;    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Date the sample was collected. Set during collection phase by Lab Technician.", example = "2025-07-20")
    private LocalDate collectedDate;

    @NotBlank(message = "Sample type is required")
    @Schema(description = "Type/category of the biospecimen", example = "BLOOD",
            allowableValues = {"BLOOD", "URINE", "TISSUE", "SALIVA", "CSF", "PLASMA", "SERUM", "OTHER"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String sampleType;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Sample processing status", example = "REQUESTED")
    private SampleStatus status;
    @Schema(description = "Manually entered tests requested for the sample based on protocol steps", example = "CBC, Lipid Panel")
    private String requestedTests;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the staff member who collected the sample", example = "tech_0001")
    private String collectedBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Business ID of the associated site", example = "SITE-0001")
    private String siteId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Name of the associated site", example = "Site Alpha")
    private String siteName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Record creation timestamp (server-generated)", example = "2025-07-20T09:30:00")
    private LocalDateTime createdAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the last person to update the sample's status", example = "tech_0001")
    private String updatedBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Timestamp of the last status update (server-generated)", example = "2025-07-21T14:10:00")
    private LocalDateTime updatedAt;
}
