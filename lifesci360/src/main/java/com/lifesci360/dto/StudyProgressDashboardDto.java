package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import java.util.Map;

@Data
@Builder
@Schema(description = "Study progress dashboard details")
public class StudyProgressDashboardDto {
    @Schema(description = "Count of active studies", example = "5")
    private long activeStudies;

    @Schema(description = "Count of completed studies", example = "3")
    private long completedStudies;

    @Schema(description = "Count of suspended studies", example = "1")
    private long suspendedStudies;

    @Schema(description = "Site performance breakdown (patients enrolled per site name)", example = "{\"Site Alpha\": 15}")
    private Map<String, Long> sitePerformance;
}
