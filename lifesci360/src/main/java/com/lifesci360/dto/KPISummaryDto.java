package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Key Performance Indicators (KPI) Summary")
public class KPISummaryDto {
    @Schema(description = "Overall patient enrollment rate percentage", example = "85.0")
    private double enrollmentRate;

    @Schema(description = "Overall sample processing rate percentage", example = "90.0")
    private double sampleProcessingRate;

    @Schema(description = "Overall visit completion rate percentage", example = "92.5")
    private double visitCompletionRate;

    @Schema(description = "Overall compliance score percentage", example = "95.0")
    private double complianceScore;

    @Schema(description = "Average lab result turnaround time in hours", example = "36.4")
    private double labResultTurnaroundTime;

    // Rich summary section
    private String reportId;
    private LocalDateTime generatedDate;
    private String generatedBy;
    private String scope;

    // Study Summary
    private long totalProtocols;
    private long activeStudies;
    private long completedStudies;
    private long totalSites;
    private long totalInvestigators;

    // Enrollment Analytics
    private long patientsEnrolled;
    private long enrollmentTarget;
    private double enrollmentPercentage;
    private double averageEnrollmentPerSite;

    // Site Performance List
    private List<SitePerformanceDto> sitePerformanceList;

    // Investigator Performance List
    private List<InvestigatorPerformanceDto> investigatorPerformanceList;

    // Sample Analytics
    private long totalSamples;
    private long samplesProcessing;
    private long samplesAnalyzed;
    private long samplesStored;
    private long samplesRejected;

    // Lab Analytics
    private long totalLabResults;
    private long labResultsNormal;
    private long labResultsAbnormal;
    private long labResultsCritical;

    // Visit Analytics
    private long totalVisits;
    private long visitsCompleted;
    private long visitsMissed;
    private long visitsRescheduled;

    // Protocol Progress
    private List<ProtocolProgressDto> protocolProgressList;

    // Dashboard Cards (flat metrics)
    private long criticalResultsCount;

    private String siteName;
    private String investigator;
    private String hospital;
    private String message;
    private String protocolId;
    private String siteId;
    private String siteAllocationId;
}
