package com.lifesci360.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Calculated compliance metrics details")
public class ComplianceMetricsDto {
    @Schema(description = "Overall system compliance score (0-100)", example = "94.5")
    private double overallComplianceScore;

    @Schema(description = "Count of active studies", example = "5")
    private long activeStudiesCount;

    @Schema(description = "Count of studies with compliance issues", example = "1")
    private long studiesWithIssuesCount;

    @Schema(description = "Count of pending regulatory actions", example = "2")
    private long pendingRegulatoryActionsCount;

    @Schema(description = "Protocol adherence rates per protocol", example = "{\"PROT-0001\": 95.0}")
    private Map<String, Double> protocolAdherenceMetrics;

    // Protocol Compliance
    private long totalProtocols;
    private long activeProtocols;
    private long completedProtocols;
    private long suspendedProtocols;
    private long protocolsMissingDocs;

    // Patient Compliance
    private long totalPatients;
    private long enrolledPatients;
    private long activePatients;
    private long withdrawnPatients;
    private long lostToFollowUpPatients;

    // Visit Compliance
    private long scheduledVisits;
    private long completedVisits;
    private long missedVisits;
    private long rescheduledVisits;
    private long overdueVisits;

    // Sample Compliance
    private long samplesRegistered;
    private long samplesProcessing;
    private long samplesAnalyzed;
    private long samplesRejected;
    private long samplesStored;

    // Lab Result Compliance
    private long totalLabResults;
    private long pendingReviewLabResults;
    private long approvedLabResults;
    private long rejectedLabResults;
    private long criticalLabResults;

    // Audit & Security
    private long totalAuditLogs;
    private long unauthorizedAccessAttempts;
    private long passwordResets;

    @Schema(description = "List of identified compliance issues")
    private List<ComplianceIssueDto> complianceIssues;
}
