package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Request model for report generation")
public class ReportRequestDto {

    @NotBlank(message = "Scope is required.")
    @Schema(description = "Scope of the report (GLOBAL, PROTOCOL, SITE, SITE_ALLOCATION)", requiredMode = Schema.RequiredMode.REQUIRED, example = "GLOBAL")
    private String scope;

    private String protocolId;
    private String siteId;
    private String siteAllocationId;
    private String allocationId; // Alias for siteAllocationId
    private String investigator;
    private String researchScientist;
    private String patientId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
}
