package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "KPI report record")
public class KPIReportDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated KPI report ID", example = "KPI-0001")
    private String reportId;

    @Schema(description = "Scope of the KPI report", example = "STUDY")
    private String scope;

    private String generatedBy;

    @Schema(description = "Calculated metrics details as a structured object", implementation = KPISummaryDto.class)
    private Object metrics;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Timestamp when report was generated", example = "2026-06-12T07:55:00")
    private LocalDateTime generatedDate;

    private String protocolId;
    private String siteId;
    private String siteName;
    private String siteAllocationId;
    private String allocationId;
    private String investigator;
    private String hospital;
}
