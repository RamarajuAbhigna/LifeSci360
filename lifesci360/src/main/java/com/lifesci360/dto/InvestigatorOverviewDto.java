package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Investigator Overview response detailing investigator profile, site, allocations, protocols, and patients")
public class InvestigatorOverviewDto {

    @Schema(description = "Business ID of the investigator", example = "INV-0001")
    private String investigatorId;

    @Schema(description = "Full name of the investigator", example = "John Smith")
    private String investigatorName;

    @Schema(description = "Assigned Site details")
    private SiteOverviewDto site;

    @Schema(description = "List of associated Allocation IDs")
    private List<String> allocationIds;

    @Schema(description = "List of Protocols associated through Allocations")
    private List<ProtocolOverviewDto> protocols;

    @Schema(description = "List of Patients enrolled in those Protocols with their visit tracking details")
    private List<com.lifesci360.dto.PatientDto> patients; // Updated type cleanly matches the User Service collection loop

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Assigned Site Overview")
    public static class SiteOverviewDto {
        @Schema(description = "Business ID of the Site", example = "STE-0001")
        private String siteId;

        @Schema(description = "Name of the Site", example = "Chennai Research Center")
        private String siteName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Associated Protocol Overview")
    public static class ProtocolOverviewDto {
        @Schema(description = "Business ID of the Protocol", example = "PRT-0001")
        private String protocolId;

        @Schema(description = "Title of the Protocol", example = "Diabetes Study")
        private String title;
    }
}