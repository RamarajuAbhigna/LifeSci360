package com.lifesci360.dto;

import com.lifesci360.constant.ProtocolStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Clinical trial protocol data transfer object. Protocols are always created in ACTIVE status.")
public class ProtocolDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated protocol business ID", example = "PROT-0001")
    private String protocolId;

    @NotBlank(message = "Protocol title is required")
    @Size(max = 200, message = "Protocol title must be at most 200 characters")
    @Schema(description = "Title of the clinical protocol", example = "Phase II Oncology Study - Compound X", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @NotBlank(message = "Protocol phase is required")
    @Schema(description = "Clinical trial phase", example = "PHASE_II",
            allowableValues = {"PHASE_I", "PHASE_II", "PHASE_III", "PHASE_IV", "PRECLINICAL"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String phase;

    @Schema(description = "Planned start date of the protocol", example = "2025-07-01")
    private LocalDate startDate;

    @FutureOrPresent(message = "Protocol end date must not be in the past")
    @Schema(description = "Planned end date of the protocol (must not be in the past or earlier than start date)", example = "2026-06-30")
    private LocalDate endDate;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY,
            description = "Protocol workflow status. Always starts as ACTIVE. Use PUT /api/protocols/{id}/status to transition.",
            example = "ACTIVE")
    private ProtocolStatus status;

    @Size(max = 2000, message = "Objective must be at most 2000 characters")
    @Schema(description = "Primary scientific objective of the protocol", example = "To evaluate the safety and efficacy of Compound X in adult oncology patients")
    private String objective;

    @Size(max = 2000, message = "Inclusion criteria must be at most 2000 characters")
    @Schema(description = "Patient inclusion criteria", example = "Adults aged 18-65, confirmed diagnosis of Stage II/III cancer, ECOG performance status 0-2")
    private String inclusionCriteria;

    @Size(max = 2000, message = "Exclusion criteria must be at most 2000 characters")
    @Schema(description = "Patient exclusion criteria", example = "Prior treatment with immunotherapy, active infection, or severe renal impairment")
    private String exclusionCriteria;

    @Size(max = 50, message = "Study code must be at most 50 characters")
    @Schema(description = "Optional short, unique study code identifier", example = "COVAX26-P3-IND")
    private String studyCode;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the user who created the protocol", example = "sci_0001")
    private String createdBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Timestamp when the protocol was created", example = "2025-06-01T09:00:00")
    private LocalDateTime createdAt;

    @jakarta.validation.constraints.NotEmpty(message = "At least one protocol step is required")
    @Schema(description = "List of structured workflow steps for the protocol. Steps are included in creation and returned in responses. (At least one step is required)", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ProtocolStepDto> steps;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "List of uploaded protocol documents. Managed via POST /api/protocols/{id}/documents")
    private List<ProtocolDocumentDto> documents;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Assigned sites for this protocol")
    private List<SiteDto> sites;
}
