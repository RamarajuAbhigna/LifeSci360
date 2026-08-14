package com.lifesci360.dto;

import com.lifesci360.constant.SiteStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Clinical trial site configuration data transfer object")
public class SiteDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Internal site allocation tracking ID", example = "ALC-0001")
    private String allocationId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated site business ID", example = "SITE-0001")
    private String siteId;

    @NotBlank(message = "Site name is required")
    @Size(max = 150, message = "Site name must be at most 150 characters")
    @Schema(description = "Name of the clinical site", example = "Metro General Hospital", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank(message = "Site location is required")
    @Size(max = 255, message = "Site location must be at most 255 characters")
    @Schema(description = "Physical location/address of the site", example = "500 Research Blvd, Boston, MA 02115", requiredMode = Schema.RequiredMode.REQUIRED)
    private String location;

    @jakarta.validation.constraints.NotNull(message = "Site status is required")
    @Schema(description = "Operational status of the site", example = "ACTIVE", requiredMode = Schema.RequiredMode.REQUIRED)
    private SiteStatus status;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "ID of the protocol assigned to this site", example = "PROT-0001")
    private String protocolId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Protocol title (server-populated)", example = "Phase II Oncology Trial")
    private String protocolTitle;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "ID of the investigator assigned to this site", example = "inv_0001")
    private String investigatorId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Investigator full name (server-populated)", example = "Dr. John Smith")
    private String investigatorName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "List of protocols assigned to this site allocation")
    private List<AssignedProtocolDto> assignedProtocols;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Assigned protocol basic details")
    public static class AssignedProtocolDto {
        @Schema(description = "Protocol business ID", example = "PROT-0001")
        private String protocolId;

        @Schema(description = "Protocol title", example = "Diabetes Study")
        private String title;
    }
}