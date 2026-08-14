package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
@Schema(description = "Trend analysis datasets for charting (suitable for Recharts)")
public class TrendDataDto {
    @Schema(description = "Enrollment trend data per month", example = "[{\"month\":\"Jan\",\"enrollments\":10}]")
    private List<Map<String, Object>> enrollmentTrends;

    @Schema(description = "Sample collection trend data per month", example = "[{\"month\":\"Jan\",\"samples\":25}]")
    private List<Map<String, Object>> sampleTrends;

    @Schema(description = "Visit completion trend data per month", example = "[{\"month\":\"Jan\",\"visits\":30}]")
    private List<Map<String, Object>> visitTrends;

    @Schema(description = "Compliance score trend data per month", example = "[{\"month\":\"Jan\",\"compliance\":95.0}]")
    private List<Map<String, Object>> complianceTrends;
}
