package com.lifesci360.dto;

import com.lifesci360.constant.SiteStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Investigator site allocation mapping details DTO")
public class SiteAllocationDto {

    @Schema(description = "Site allocation tracking ID", example = "ALC-0001")
    private String allocationId;

    @Schema(description = "Site business ID", example = "STE-0001")
    private String siteId;

    @Schema(description = "Name of the clinical site", example = "Metro General Hospital")
    private String siteName;

    @Schema(description = "ID of the investigator assigned to this site", example = "INV-0001")
    private String investigatorId;

    @Schema(description = "Investigator full name", example = "Dr. John Smith")
    private String investigatorName;

    @Schema(description = "Status of the site allocation (ACTIVE, INACTIVE)", example = "ACTIVE")
    private SiteStatus status;
}
