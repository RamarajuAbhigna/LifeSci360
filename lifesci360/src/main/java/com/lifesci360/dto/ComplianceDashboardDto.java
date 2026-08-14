package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Compliance dashboard summary metrics")
public class ComplianceDashboardDto {
    @Schema(description = "Overall system compliance score (0-100)", example = "94.5")
    private double overallComplianceScore;

    @Schema(description = "Count of active studies", example = "5")
    private long activeStudiesCount;

    @Schema(description = "Count of studies with compliance issues", example = "1")
    private long studiesWithIssuesCount;

    @Schema(description = "Count of pending regulatory actions", example = "2")
    private long pendingRegulatoryActionsCount;

    @Schema(description = "Protocol adherence rates per protocol (map of protocolId to adherence percentage)", example = "{\"PROT-0001\": 95.0}")
    private Map<String, Double> protocolAdherenceMetrics;

    // Rich summary section
    private String reportId;
    private LocalDateTime generatedDate;
    private String generatedBy;
    private String scope;
    private String complianceStatus;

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

    // Issues list
    private List<ComplianceIssueDto> complianceIssues;

    private String siteName;
    private String investigator;
    private String hospital;
    private String message;
    private String protocolId;
    private String siteId;
    private String siteAllocationId;
}
