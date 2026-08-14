package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.AuditLogDto;
import com.lifesci360.dto.ComplianceDashboardDto;
import com.lifesci360.dto.ComplianceIssueDto;
import com.lifesci360.dto.ComplianceMetricsDto;
import com.lifesci360.dto.ComplianceReportDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * Computes compliance metrics/scores for a given scope (GLOBAL, PROTOCOL, SITE or
 * SITE_ALLOCATION) and manages saved compliance reports.
 */
@Service
@Slf4j
public class ComplianceService {

    private final ComplianceReportRepository complianceReportRepository;
    private final AuditLogRepository auditLogRepository;
    private final ProtocolRepository protocolRepository;
    private final VisitRepository visitRepository;
    private final UserRepository userRepository;
    private final LabResultRepository labResultRepository;
    private final SampleRepository sampleRepository;
    private final PatientRepository patientRepository;
    private final AuditLogService auditLogService;
    private final SiteRepository siteRepository;
    private final SiteAllocationRepository siteAllocationRepository;
    private final NotificationService notificationService;

    public ComplianceService(ComplianceReportRepository complianceReportRepository,
                              AuditLogRepository auditLogRepository,
                              ProtocolRepository protocolRepository,
                              VisitRepository visitRepository,
                              UserRepository userRepository,
                              LabResultRepository labResultRepository,
                              SampleRepository sampleRepository,
                              PatientRepository patientRepository,
                              AuditLogService auditLogService,
                              SiteRepository siteRepository,
                              SiteAllocationRepository siteAllocationRepository,
                              NotificationService notificationService) {
        this.complianceReportRepository = complianceReportRepository;
        this.auditLogRepository = auditLogRepository;
        this.protocolRepository = protocolRepository;
        this.visitRepository = visitRepository;
        this.userRepository = userRepository;
        this.labResultRepository = labResultRepository;
        this.sampleRepository = sampleRepository;
        this.patientRepository = patientRepository;
        this.auditLogService = auditLogService;
        this.siteRepository = siteRepository;
        this.siteAllocationRepository = siteAllocationRepository;
        this.notificationService = notificationService;
    }

    // ---------------------------------------------------------------------
    // Scope resolution
    // ---------------------------------------------------------------------

    /** Holds the normalized scope plus whichever identifier applies to it. */
    private static class ScopeContext {
        String scopeUpper;
        String protocolId;
        String siteId;
        SiteAllocation allocation;
    }

    private String normalizeProtocolId(String id) {
        if (id == null) return null;
        String trimmed = id.trim();
        if (trimmed.toUpperCase().startsWith("PROT-")) {
            return "PRT-" + trimmed.substring(5);
        }
        return trimmed;
    }

    public void validateScope(String scope) {
        resolveScope(scope, null, null, null);
    }

    /**
     * Validates and normalizes the scope. A bare prefixed ID (PRT-/STE-/ALC-) may be
     * passed directly as the scope value instead of using the separate id params.
     */
    private ScopeContext resolveScope(String scope, String protocolId, String siteId, String siteAllocationId) {
        // No scope provided defaults to GLOBAL rather than failing the request.
        String scopeUpper = blank(scope) ? "GLOBAL" : scope.trim().toUpperCase();
        if (scopeUpper.startsWith("PRT-") || scopeUpper.startsWith("PROT-")) {
            protocolId = scopeUpper;
            scopeUpper = "PROTOCOL";
        } else if (scopeUpper.startsWith("STE-")) {
            siteId = scopeUpper;
            scopeUpper = "SITE";
        } else if (scopeUpper.startsWith("ALC-")) {
            siteAllocationId = scopeUpper;
            scopeUpper = "SITE_ALLOCATION";
        }

        ScopeContext ctx = new ScopeContext();
        ctx.scopeUpper = scopeUpper;

        switch (scopeUpper) {
            case "GLOBAL":
                break;
            case "PROTOCOL":
                if (blank(protocolId)) {
                    throw new BadRequestException("Protocol ID is required for PROTOCOL scope.");
                }
                ctx.protocolId = normalizeProtocolId(protocolId);
                protocolRepository.findById(ctx.protocolId)
                        .orElseThrow(() -> new ResourceNotFoundException("Protocol not found."));
                break;
            case "SITE":
                if (blank(siteId)) {
                    throw new BadRequestException("Site ID is required for SITE scope.");
                }
                ctx.siteId = siteId.trim();
                siteRepository.findById(ctx.siteId)
                        .orElseThrow(() -> new ResourceNotFoundException("Site not found."));
                break;
            case "SITE_ALLOCATION":
                if (blank(siteAllocationId)) {
                    throw new BadRequestException("Allocation ID is required for SITE_ALLOCATION scope.");
                }
                ctx.allocation = siteAllocationRepository.findById(siteAllocationId.trim())
                        .orElseThrow(() -> new ResourceNotFoundException("Site Allocation not found."));
                break;
            default:
                throw new BadRequestException("Invalid report scope.");
        }
        return ctx;
    }

    private boolean blank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private <E extends Enum<E>> boolean isValidEnum(Class<E> enumClass, String value) {
        if (value == null) return false;
        try {
            Enum.valueOf(enumClass, value.trim().toUpperCase());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** True if the given username's home site matches siteId. */
    private boolean isAtSite(Map<String, User> userCache, String username, String siteId) {
        if (username == null || siteId == null) return false;
        User u = userCache.get(username);
        return u != null && u.getAssignedSite() != null && u.getAssignedSite().getSiteId().equalsIgnoreCase(siteId);
    }

    /** True if the given username is the investigator on this site allocation. */
    private boolean isAllocationInvestigator(SiteAllocation allocation, String username) {
        return allocation != null && allocation.getInvestigator() != null && username != null
                && username.equalsIgnoreCase(allocation.getInvestigator().getUsername());
    }

    // ---------------------------------------------------------------------
    // Filtering — one direct rule per scope, per entity type
    // ---------------------------------------------------------------------

    private List<Protocol> filterProtocols(List<Protocol> all, ScopeContext ctx, String investigator,
                                            String researchScientist, String status) {
        return all.stream().filter(p -> {
            switch (ctx.scopeUpper) {
                case "PROTOCOL":
                    if (!p.getProtocolId().equalsIgnoreCase(ctx.protocolId)) return false;
                    break;
                case "SITE":
                    boolean atSite = p.getAllocations().stream()
                            .anyMatch(a -> a.getSite() != null && a.getSite().getSiteId().equalsIgnoreCase(ctx.siteId));
                    if (!atSite) return false;
                    break;
                case "SITE_ALLOCATION":
                    boolean hasAllocation = p.getAllocations().stream()
                            .anyMatch(a -> a.getAllocationId().equalsIgnoreCase(ctx.allocation.getAllocationId()));
                    if (!hasAllocation) return false;
                    break;
                default:
                    break;
            }
            if (!blank(investigator)) {
                boolean hasInvestigator = p.getAllocations().stream().anyMatch(a -> a.getInvestigator() != null &&
                        (a.getInvestigator().getUsername().equalsIgnoreCase(investigator)
                                || a.getInvestigator().getId().equalsIgnoreCase(investigator)));
                if (!hasInvestigator) return false;
            }
            if (!blank(researchScientist)) {
                if (p.getCreatedBy() == null || !p.getCreatedBy().equalsIgnoreCase(researchScientist)) return false;
            }
            if (!blank(status) && isValidEnum(ProtocolStatus.class, status)) {
                if (p.getStatus() == null || !p.getStatus().name().equalsIgnoreCase(status)) return false;
            }
            return true;
        }).collect(Collectors.toList());
    }

    private List<Patient> filterPatients(List<Patient> all, ScopeContext ctx, Map<String, User> userCache,
                                          String patientId, String investigator, String researchScientist,
                                          String status, LocalDateTime startDate, LocalDateTime endDate) {
        return all.stream().filter(p -> {
            switch (ctx.scopeUpper) {
                case "PROTOCOL":
                    if (p.getProtocol() == null || !p.getProtocol().getProtocolId().equalsIgnoreCase(ctx.protocolId)) return false;
                    break;
                case "SITE":
                    if (!isAtSite(userCache, p.getEnrolledBy(), ctx.siteId)) return false;
                    break;
                case "SITE_ALLOCATION":
                    if (!isAllocationInvestigator(ctx.allocation, p.getEnrolledBy())) return false;
                    break;
                default:
                    break;
            }
            if (!blank(patientId) && !p.getPatientId().equalsIgnoreCase(patientId)) return false;
            if (!blank(investigator) && (p.getEnrolledBy() == null || !p.getEnrolledBy().equalsIgnoreCase(investigator))) return false;
            if (!blank(researchScientist)) {
                if (p.getProtocol() == null || p.getProtocol().getCreatedBy() == null
                        || !p.getProtocol().getCreatedBy().equalsIgnoreCase(researchScientist)) return false;
            }
            if (!blank(status) && isValidEnum(PatientStatus.class, status)) {
                if (p.getEnrollmentStatus() == null || !p.getEnrollmentStatus().name().equalsIgnoreCase(status)) return false;
            }
            if (startDate != null && p.getEnrolledDate() != null && p.getEnrolledDate().isBefore(startDate.toLocalDate())) return false;
            if (endDate != null && p.getEnrolledDate() != null && p.getEnrolledDate().isAfter(endDate.toLocalDate())) return false;
            return true;
        }).collect(Collectors.toList());
    }

    private List<Visit> filterVisits(List<Visit> all, ScopeContext ctx, Map<String, User> userCache,
                                      String patientId, String investigator, String researchScientist,
                                      String status, LocalDateTime startDate, LocalDateTime endDate) {
        return all.stream().filter(v -> {
            String enrolledBy = v.getPatient() != null ? v.getPatient().getEnrolledBy() : null;
            switch (ctx.scopeUpper) {
                case "PROTOCOL":
                    if (v.getProtocol() == null || !v.getProtocol().getProtocolId().equalsIgnoreCase(ctx.protocolId)) return false;
                    break;
                case "SITE":
                    if (!isAtSite(userCache, enrolledBy, ctx.siteId)) return false;
                    break;
                case "SITE_ALLOCATION":
                    if (!isAllocationInvestigator(ctx.allocation, enrolledBy)) return false;
                    break;
                default:
                    break;
            }
            if (!blank(patientId) && !v.getPatient().getPatientId().equalsIgnoreCase(patientId)) return false;
            if (!blank(investigator) && (enrolledBy == null || !enrolledBy.equalsIgnoreCase(investigator))) return false;
            if (!blank(researchScientist)) {
                if (v.getProtocol() == null || v.getProtocol().getCreatedBy() == null
                        || !v.getProtocol().getCreatedBy().equalsIgnoreCase(researchScientist)) return false;
            }
            if (!blank(status) && isValidEnum(VisitStatus.class, status)) {
                if (v.getStatus() == null || !v.getStatus().name().equalsIgnoreCase(status)) return false;
            }
            if (startDate != null && v.getVisitDate() != null && v.getVisitDate().isBefore(startDate.toLocalDate())) return false;
            if (endDate != null && v.getVisitDate() != null && v.getVisitDate().isAfter(endDate.toLocalDate())) return false;
            return true;
        }).collect(Collectors.toList());
    }

    private List<Sample> filterSamples(List<Sample> all, ScopeContext ctx, Map<String, User> userCache,
                                        String patientId, String investigator, String researchScientist,
                                        String status, LocalDateTime startDate, LocalDateTime endDate) {
        return all.stream().filter(s -> {
            switch (ctx.scopeUpper) {
                case "PROTOCOL":
                    if (s.getProtocol() == null || !s.getProtocol().getProtocolId().equalsIgnoreCase(ctx.protocolId)) return false;
                    break;
                case "SITE":
                    if (!isAtSite(userCache, s.getCollectedBy(), ctx.siteId)) return false;
                    break;
                case "SITE_ALLOCATION":
                    if (!isAllocationInvestigator(ctx.allocation, s.getCollectedBy())) return false;
                    break;
                default:
                    break;
            }
            if (!blank(patientId) && !s.getPatient().getPatientId().equalsIgnoreCase(patientId)) return false;
            if (!blank(investigator) && (s.getCollectedBy() == null || !s.getCollectedBy().equalsIgnoreCase(investigator))) return false;
            if (!blank(researchScientist)) {
                if (s.getProtocol() == null || s.getProtocol().getCreatedBy() == null
                        || !s.getProtocol().getCreatedBy().equalsIgnoreCase(researchScientist)) return false;
            }
            if (!blank(status) && isValidEnum(SampleStatus.class, status)) {
                if (s.getStatus() == null || !s.getStatus().name().equalsIgnoreCase(status)) return false;
            }
            if (startDate != null && s.getCollectedDate() != null && s.getCollectedDate().isBefore(startDate.toLocalDate())) return false;
            if (endDate != null && s.getCollectedDate() != null && s.getCollectedDate().isAfter(endDate.toLocalDate())) return false;
            return true;
        }).collect(Collectors.toList());
    }

    private List<LabResult> filterLabResults(List<LabResult> all, ScopeContext ctx, Map<String, User> userCache,
                                              String patientId, String investigator, String researchScientist,
                                              String status, LocalDateTime startDate, LocalDateTime endDate) {
        return all.stream().filter(r -> {
            Sample sample = r.getSample();
            String collectedBy = sample != null ? sample.getCollectedBy() : null;
            switch (ctx.scopeUpper) {
                case "PROTOCOL":
                    if (sample == null || sample.getProtocol() == null || !sample.getProtocol().getProtocolId().equalsIgnoreCase(ctx.protocolId)) return false;
                    break;
                case "SITE":
                    if (!isAtSite(userCache, collectedBy, ctx.siteId)) return false;
                    break;
                case "SITE_ALLOCATION":
                    if (!isAllocationInvestigator(ctx.allocation, collectedBy)) return false;
                    break;
                default:
                    break;
            }
            if (!blank(patientId) && (sample == null || !sample.getPatient().getPatientId().equalsIgnoreCase(patientId))) return false;
            if (!blank(investigator) && (collectedBy == null || !collectedBy.equalsIgnoreCase(investigator))) return false;
            if (!blank(researchScientist)) {
                if (sample == null || sample.getProtocol() == null || sample.getProtocol().getCreatedBy() == null
                        || !sample.getProtocol().getCreatedBy().equalsIgnoreCase(researchScientist)) return false;
            }
            if (!blank(status) && isValidEnum(LabResultStatus.class, status)) {
                if (r.getStatus() == null || !r.getStatus().name().equalsIgnoreCase(status)) return false;
            }
            if (startDate != null && r.getResultDate() != null && r.getResultDate().isBefore(startDate)) return false;
            if (endDate != null && r.getResultDate() != null && r.getResultDate().isAfter(endDate)) return false;
            return true;
        }).collect(Collectors.toList());
    }

    /**
     * Audit logs have no direct protocol/site relation in the schema, so they are
     * reported at the system level (not scoped) and only filtered by who performed
     * the action and when — both fields the log actually has.
     */
    private List<AuditLog> filterAuditLogs(List<AuditLog> all, String investigator, String researchScientist,
                                            LocalDateTime startDate, LocalDateTime endDate) {
        return all.stream().filter(l -> {
            if (!blank(investigator) && (l.getPerformedBy() == null || !l.getPerformedBy().equalsIgnoreCase(investigator))) return false;
            if (!blank(researchScientist) && (l.getPerformedBy() == null || !l.getPerformedBy().equalsIgnoreCase(researchScientist))) return false;
            if (startDate != null && l.getPerformedAt() != null && l.getPerformedAt().isBefore(startDate)) return false;
            if (endDate != null && l.getPerformedAt() != null && l.getPerformedAt().isAfter(endDate)) return false;
            return true;
        }).collect(Collectors.toList());
    }

    // ---------------------------------------------------------------------
    // Dashboard
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public ComplianceDashboardDto getComplianceDashboard(
            String scope, String protocolId, String siteId, String siteAllocationId,
            String investigator, String researchScientist, String patientId,
            LocalDateTime startDate, LocalDateTime endDate, String status) {

        ScopeContext ctx = resolveScope(scope, protocolId, siteId, siteAllocationId);

        Map<String, User> userCache = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUsername, u -> u, (u1, u2) -> u1));

        List<Protocol> protocols = filterProtocols(protocolRepository.findAll(), ctx, investigator, researchScientist, status);
        List<Patient> patients = filterPatients(patientRepository.findAll(), ctx, userCache, patientId, investigator, researchScientist, status, startDate, endDate);
        List<Visit> visits = filterVisits(visitRepository.findAll(), ctx, userCache, patientId, investigator, researchScientist, status, startDate, endDate);
        List<Sample> samples = filterSamples(sampleRepository.findAll(), ctx, userCache, patientId, investigator, researchScientist, status, startDate, endDate);
        List<LabResult> labResults = filterLabResults(labResultRepository.findAll(), ctx, userCache, patientId, investigator, researchScientist, status, startDate, endDate);
        List<AuditLog> auditLogs = filterAuditLogs(auditLogRepository.findAll(), investigator, researchScientist, startDate, endDate);

        if (protocols.isEmpty() && patients.isEmpty() && visits.isEmpty() && samples.isEmpty() && labResults.isEmpty()) {
            return ComplianceDashboardDto.builder()
                    .scope(ctx.scopeUpper)
                    .overallComplianceScore(0.0)
                    .complianceStatus("NO_DATA")
                    .message("No data available for the selected scope.")
                    .build();
        }

        // Protocol counts
        long totalProt = protocols.size();
        long activeProt = protocols.stream().filter(p -> p.getStatus() == ProtocolStatus.ACTIVE).count();
        long completedProt = protocols.stream().filter(p -> p.getStatus() == ProtocolStatus.COMPLETED).count();
        long suspendedProt = protocols.stream().filter(p -> p.getStatus() == ProtocolStatus.SUSPENDED).count();
        long protocolsMissingDocs = protocols.stream().filter(p -> p.getDocuments() == null || p.getDocuments().isEmpty()).count();

        // Patient counts
        long totalPat = patients.size();
        long enrolledPat = patients.stream().filter(p -> p.getEnrollmentStatus() == PatientStatus.ENROLLED).count();
        long activePat = patients.stream().filter(p -> p.getEnrollmentStatus() == PatientStatus.ACTIVE).count();
        long withdrawnPat = patients.stream().filter(p -> p.getEnrollmentStatus() == PatientStatus.WITHDRAWN).count();
        long lostToFollowUpPat = patients.stream().filter(p -> p.getEnrollmentStatus() == PatientStatus.SCREEN_FAILED).count();

        // Visit counts
        long scheduledVis = visits.stream().filter(v -> v.getStatus() == VisitStatus.SCHEDULED).count();
        long completedVis = visits.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
        long missedVis = visits.stream().filter(v -> v.getStatus() == VisitStatus.MISSED).count();
        long rescheduledVis = visits.stream().filter(v -> v.getStatus() == VisitStatus.RESCHEDULED).count();
        long overdueVis = visits.stream()
                .filter(v -> (v.getStatus() == VisitStatus.SCHEDULED || v.getStatus() == VisitStatus.RESCHEDULED)
                        && v.getVisitDate() != null && v.getVisitDate().isBefore(LocalDate.now()))
                .count();

        // Sample counts
        long samplesReg = samples.size();
        long samplesProc = samples.stream().filter(s -> s.getStatus() == SampleStatus.PROCESSING).count();
        long samplesAnal = samples.stream().filter(s -> s.getStatus() == SampleStatus.ANALYZED).count();
        long samplesRej = samples.stream().filter(s -> s.getStatus() == SampleStatus.REJECTED).count();
        long samplesStor = samples.stream().filter(s -> s.getStatus() == SampleStatus.STORED).count();

        // Lab result counts
        long totalLab = labResults.size();
        long pendingReviewLab = labResults.stream().filter(r -> r.getStatus() == LabResultStatus.PENDING).count();
        long approvedLab = labResults.stream().filter(r -> r.getStatus() == LabResultStatus.APPROVED).count();
        long rejectedLab = labResults.stream().filter(r -> r.getStatus() == LabResultStatus.REJECTED).count();
        long criticalLab = labResults.stream().filter(r -> r.getSeverity() == Severity.CRITICAL).count();
        long criticalPendingLab = labResults.stream()
                .filter(r -> r.getSeverity() == Severity.CRITICAL && r.getStatus() == LabResultStatus.PENDING)
                .count();

        // Audit & security counts
        long totalAud = auditLogs.size();
        long unauthorizedAccess = auditLogs.stream()
                .filter(l -> l.getAction() != null && l.getAction().toUpperCase().contains("UNAUTHORIZED"))
                .count();
        long passwordResets = auditLogs.stream()
                .filter(l -> l.getAction() != null && l.getAction().toUpperCase().contains("PASSWORD"))
                .count();

        // Compliance Health Score: start at 100 and deduct points per issue found.
        // Heavier penalties for higher-severity issues.
        double score = 100.0;
        score -= overdueVis * 2.0;
        score -= missedVis * 3.0;
        score -= samplesRej * 2.0;
        score -= suspendedProt * 5.0;
        score -= criticalPendingLab * 5.0;
        score -= unauthorizedAccess * 5.0;
        double overallScore = Math.round(Math.max(0.0, Math.min(100.0, score)) * 10.0) / 10.0;

        String compStatus;
        if (overallScore >= 90.0) {
            compStatus = "COMPLIANT";
        } else if (overallScore >= 75.0) {
            compStatus = "PARTIALLY_COMPLIANT";
        } else {
            compStatus = "NON_COMPLIANT";
        }

        // Issues list — one entry per category of problem found, mirroring the score deductions above.
        List<ComplianceIssueDto> issues = new ArrayList<>();
        if (overdueVis > 0) issues.add(new ComplianceIssueDto("HIGH", overdueVis + " overdue visits"));
        if (missedVis > 0) issues.add(new ComplianceIssueDto("HIGH", missedVis + " missed visits"));
        if (criticalPendingLab > 0) issues.add(new ComplianceIssueDto("HIGH", criticalPendingLab + " critical lab results pending review"));
        if (unauthorizedAccess > 0) issues.add(new ComplianceIssueDto("HIGH", unauthorizedAccess + " unauthorized access attempts flagged"));
        if (suspendedProt > 0) issues.add(new ComplianceIssueDto("MEDIUM", suspendedProt + " suspended protocol(s)"));
        if (samplesRej > 0) issues.add(new ComplianceIssueDto("MEDIUM", samplesRej + " rejected samples"));
        if (protocolsMissingDocs > 0) issues.add(new ComplianceIssueDto("MEDIUM", protocolsMissingDocs + " protocol(s) missing required documents"));

        // Per-protocol visit adherence (% of visits completed, out of completed+missed+overdue)
        Map<String, Double> adherenceMap = new HashMap<>();
        Map<String, List<Visit>> visitsByProtocol = visits.stream()
                .filter(v -> v.getProtocol() != null)
                .collect(Collectors.groupingBy(v -> v.getProtocol().getProtocolId()));
        for (Protocol p : protocols) {
            List<Visit> pVisits = visitsByProtocol.getOrDefault(p.getProtocolId(), Collections.emptyList());
            long pCompleted = pVisits.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
            long pMissed = pVisits.stream().filter(v -> v.getStatus() == VisitStatus.MISSED).count();
            long pOverdue = pVisits.stream()
                    .filter(v -> (v.getStatus() == VisitStatus.SCHEDULED || v.getStatus() == VisitStatus.RESCHEDULED)
                            && v.getVisitDate() != null && v.getVisitDate().isBefore(LocalDate.now()))
                    .count();
            double pAdherence = (pCompleted + pMissed + pOverdue == 0) ? 100.0 : (pCompleted * 100.0) / (pCompleted + pMissed + pOverdue);
            adherenceMap.put(p.getProtocolId(), Math.round(pAdherence * 10.0) / 10.0);
        }

        // Active protocols currently showing a missed/overdue visit or a rejected sample
        Set<String> protocolsWithIssues = new HashSet<>();
        for (Visit v : visits) {
            boolean flagged = v.getStatus() == VisitStatus.MISSED
                    || ((v.getStatus() == VisitStatus.SCHEDULED || v.getStatus() == VisitStatus.RESCHEDULED)
                            && v.getVisitDate() != null && v.getVisitDate().isBefore(LocalDate.now()));
            if (flagged && v.getProtocol() != null) {
                protocolsWithIssues.add(v.getProtocol().getProtocolId());
            }
        }
        for (Sample s : samples) {
            if (s.getStatus() == SampleStatus.REJECTED && s.getProtocol() != null) {
                protocolsWithIssues.add(s.getProtocol().getProtocolId());
            }
        }
        long activeWithIssues = protocols.stream()
                .filter(p -> p.getStatus() == ProtocolStatus.ACTIVE && protocolsWithIssues.contains(p.getProtocolId()))
                .count();

        String siteName = null;
        String investigatorName = null;
        String hospitalName = null;
        if ("SITE".equals(ctx.scopeUpper)) {
            Site s = siteRepository.findById(ctx.siteId).orElse(null);
            if (s != null) {
                siteName = s.getName();
                hospitalName = s.getName();
            }
        } else if ("SITE_ALLOCATION".equals(ctx.scopeUpper) && ctx.allocation != null) {
            siteName = ctx.allocation.getSite() != null ? ctx.allocation.getSite().getName() : null;
            hospitalName = siteName;
            if (ctx.allocation.getInvestigator() != null) {
                investigatorName = ctx.allocation.getInvestigator().getFirstName() + " " + ctx.allocation.getInvestigator().getLastName();
            }
        }

        return ComplianceDashboardDto.builder()
                .overallComplianceScore(overallScore)
                .activeStudiesCount(activeProt)
                .studiesWithIssuesCount(activeWithIssues)
                .pendingRegulatoryActionsCount(suspendedProt)
                .protocolAdherenceMetrics(adherenceMap)
                .scope(ctx.scopeUpper)
                .complianceStatus(compStatus)
                .totalProtocols(totalProt)
                .activeProtocols(activeProt)
                .completedProtocols(completedProt)
                .suspendedProtocols(suspendedProt)
                .protocolsMissingDocs(protocolsMissingDocs)
                .totalPatients(totalPat)
                .enrolledPatients(enrolledPat)
                .activePatients(activePat)
                .withdrawnPatients(withdrawnPat)
                .lostToFollowUpPatients(lostToFollowUpPat)
                .scheduledVisits(scheduledVis)
                .completedVisits(completedVis)
                .missedVisits(missedVis)
                .rescheduledVisits(rescheduledVis)
                .overdueVisits(overdueVis)
                .samplesRegistered(samplesReg)
                .samplesProcessing(samplesProc)
                .samplesAnalyzed(samplesAnal)
                .samplesRejected(samplesRej)
                .samplesStored(samplesStor)
                .totalLabResults(totalLab)
                .pendingReviewLabResults(pendingReviewLab)
                .approvedLabResults(approvedLab)
                .rejectedLabResults(rejectedLab)
                .criticalLabResults(criticalLab)
                .totalAuditLogs(totalAud)
                .unauthorizedAccessAttempts(unauthorizedAccess)
                .passwordResets(passwordResets)
                .complianceIssues(issues.isEmpty() ? null : issues)
                .siteName(siteName)
                .investigator(investigatorName)
                .hospital(hospitalName)
                .protocolId(ctx.protocolId)
                .siteId(ctx.siteId)
                .siteAllocationId(ctx.allocation != null ? ctx.allocation.getAllocationId() : null)
                .build();
    }

    // ---------------------------------------------------------------------
    // Audit log search (unchanged passthrough)
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<AuditLogDto> searchAuditLogs(String username, String role, String module,
            String actionType, LocalDateTime startDate, LocalDateTime endDate, org.springframework.data.domain.Pageable pageable) {
        return auditLogRepository.search(
                blankToNull(username), blankToNull(role), blankToNull(module), blankToNull(actionType),
                startDate, endDate, pageable
        ).map(this::mapAuditToDto);
    }

    private String blankToNull(String value) {
        return blank(value) ? null : value.trim();
    }

    // ---------------------------------------------------------------------
    // Reports
    // ---------------------------------------------------------------------

    @Transactional
    public ComplianceReportDto createReport(
            String scope, String protocolId, String siteId, String siteAllocationId,
            String investigator, String researchScientist, String patientId,
            LocalDateTime startDate, LocalDateTime endDate, String status) {

        ComplianceDashboardDto dashboard = getComplianceDashboard(scope, protocolId, siteId, siteAllocationId,
                investigator, researchScientist, patientId, startDate, endDate, status);

        String username = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getName() : "SYSTEM";

        dashboard.setGeneratedBy(username);
        dashboard.setGeneratedDate(LocalDateTime.now());

        String metricsJson;
        try {
            metricsJson = new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                    .writeValueAsString(dashboard);
        } catch (Exception e) {
            metricsJson = "{}";
        }

        ComplianceReport report = ComplianceReport.builder()
                .scope(dashboard.getScope())
                .metrics(metricsJson)
                .generatedDate(LocalDateTime.now())
                .build();

        ComplianceReport saved = complianceReportRepository.save(report);
        auditLogService.log("COMPLIANCE_REPORT_CREATE", "Generated compliance report for scope=" + dashboard.getScope() + " (ID: " + saved.getReportId() + ")");

        String title = "COMPLIANCE REPORT: Scope " + dashboard.getScope();
        String message = "Compliance Report Generated: A new compliance report (ID: " + saved.getReportId() + ") has been generated for scope " + dashboard.getScope() + " with a score of " + dashboard.getOverallComplianceScore();
        String category = "INFO";
        if (dashboard.getOverallComplianceScore() < 75.0) {
            category = "CRITICAL";
            message = "Compliance Alert: A NON_COMPLIANT report (ID: " + saved.getReportId() + ") was generated for scope " + dashboard.getScope() + " with a score of " + dashboard.getOverallComplianceScore();
        } else if (dashboard.getOverallComplianceScore() < 90.0) {
            category = "WARNING";
            message = "Compliance Alert: A PARTIALLY_COMPLIANT report (ID: " + saved.getReportId() + ") was generated for scope " + dashboard.getScope() + " with a score of " + dashboard.getOverallComplianceScore();
        }
        notificationService.sendNotificationToRole(com.lifesci360.constant.RoleName.ROLE_REGULATORY_OFFICER, title, message, category);
        notificationService.sendNotificationToRole(com.lifesci360.constant.RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, category);

        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public ComplianceReportDto getReportById(String id) {
        ComplianceReport report = complianceReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compliance report not found with ID: " + id));
        return mapToDto(report);
    }

    @Transactional(readOnly = true)
    public List<ComplianceReportDto> searchReports(String scope) {
        List<ComplianceReport> reports = complianceReportRepository.findAllByOrderByGeneratedDateDesc();
        if (!blank(scope)) {
            reports = reports.stream()
                    .filter(r -> r.getScope().equalsIgnoreCase(scope.trim()))
                    .collect(Collectors.toList());
        }
        return reports.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public String exportReportCsv(String id) {
        ComplianceReport report = complianceReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compliance report not found with ID: " + id));

        ComplianceReportDto dto = mapToDto(report);
        ComplianceMetricsDto m = dto.getMetrics();

        StringBuilder csv = new StringBuilder();
        csv.append("Metric,Value\n");
        csv.append("Report ID,").append(dto.getReportId()).append("\n");
        csv.append("Scope,").append(dto.getScope()).append("\n");
        csv.append("Generated By,").append(dto.getGeneratedBy()).append("\n");
        csv.append("Generated Date,").append(dto.getGeneratedDate()).append("\n");
        csv.append("Compliance Status,").append(dto.getComplianceStatus()).append("\n");

        if (m != null) {
            csv.append("Overall Compliance Score,").append(m.getOverallComplianceScore()).append("\n");
            csv.append("Active Studies,").append(m.getActiveStudiesCount()).append("\n");
            csv.append("Studies With Issues,").append(m.getStudiesWithIssuesCount()).append("\n");
            csv.append("Pending Regulatory Actions,").append(m.getPendingRegulatoryActionsCount()).append("\n");
            csv.append("Total Protocols,").append(m.getTotalProtocols()).append("\n");
            csv.append("Active Protocols,").append(m.getActiveProtocols()).append("\n");
            csv.append("Completed Protocols,").append(m.getCompletedProtocols()).append("\n");
            csv.append("Suspended Protocols,").append(m.getSuspendedProtocols()).append("\n");
            csv.append("Protocols Missing Docs,").append(m.getProtocolsMissingDocs()).append("\n");
            csv.append("Total Patients,").append(m.getTotalPatients()).append("\n");
            csv.append("Enrolled Patients,").append(m.getEnrolledPatients()).append("\n");
            csv.append("Active Patients,").append(m.getActivePatients()).append("\n");
            csv.append("Withdrawn Patients,").append(m.getWithdrawnPatients()).append("\n");
            csv.append("Scheduled Visits,").append(m.getScheduledVisits()).append("\n");
            csv.append("Completed Visits,").append(m.getCompletedVisits()).append("\n");
            csv.append("Missed Visits,").append(m.getMissedVisits()).append("\n");
            csv.append("Overdue Visits,").append(m.getOverdueVisits()).append("\n");
            csv.append("Samples Registered,").append(m.getSamplesRegistered()).append("\n");
            csv.append("Samples Rejected,").append(m.getSamplesRejected()).append("\n");
            csv.append("Total Lab Results,").append(m.getTotalLabResults()).append("\n");
            csv.append("Critical Lab Results,").append(m.getCriticalLabResults()).append("\n");
            csv.append("Total Audit Logs,").append(m.getTotalAuditLogs()).append("\n");
            csv.append("Unauthorized Access Attempts,").append(m.getUnauthorizedAccessAttempts()).append("\n");

            if (m.getComplianceIssues() != null) {
                for (ComplianceIssueDto issue : m.getComplianceIssues()) {
                    csv.append("Issue (").append(issue.getSeverity()).append("),")
                            .append(issue.getIssue().replace(",", ";")).append("\n");
                }
            }
        }

        return csv.toString();
    }

    private ComplianceReportDto mapToDto(ComplianceReport report) {
        String generatedBy = "SYSTEM";
        String complianceStatus = "COMPLIANT";
        ComplianceMetricsDto metricsDto = null;

        String protocolId = null;
        String siteId = null;
        String siteName = null;
        String siteAllocationId = null;
        String investigator = null;
        String hospital = null;

        try {
            ComplianceDashboardDto dash = new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                    .readValue(report.getMetrics(), ComplianceDashboardDto.class);

            generatedBy = dash.getGeneratedBy();
            complianceStatus = dash.getComplianceStatus();
            protocolId = dash.getProtocolId();
            siteId = dash.getSiteId();
            siteName = dash.getSiteName();
            siteAllocationId = dash.getSiteAllocationId();
            investigator = dash.getInvestigator();
            hospital = dash.getHospital();

            metricsDto = ComplianceMetricsDto.builder()
                    .overallComplianceScore(dash.getOverallComplianceScore())
                    .activeStudiesCount(dash.getActiveStudiesCount())
                    .studiesWithIssuesCount(dash.getStudiesWithIssuesCount())
                    .pendingRegulatoryActionsCount(dash.getPendingRegulatoryActionsCount())
                    .protocolAdherenceMetrics(dash.getProtocolAdherenceMetrics())
                    .totalProtocols(dash.getTotalProtocols())
                    .activeProtocols(dash.getActiveProtocols())
                    .completedProtocols(dash.getCompletedProtocols())
                    .suspendedProtocols(dash.getSuspendedProtocols())
                    .protocolsMissingDocs(dash.getProtocolsMissingDocs())
                    .totalPatients(dash.getTotalPatients())
                    .enrolledPatients(dash.getEnrolledPatients())
                    .activePatients(dash.getActivePatients())
                    .withdrawnPatients(dash.getWithdrawnPatients())
                    .lostToFollowUpPatients(dash.getLostToFollowUpPatients())
                    .scheduledVisits(dash.getScheduledVisits())
                    .completedVisits(dash.getCompletedVisits())
                    .missedVisits(dash.getMissedVisits())
                    .rescheduledVisits(dash.getRescheduledVisits())
                    .overdueVisits(dash.getOverdueVisits())
                    .samplesRegistered(dash.getSamplesRegistered())
                    .samplesProcessing(dash.getSamplesProcessing())
                    .samplesAnalyzed(dash.getSamplesAnalyzed())
                    .samplesRejected(dash.getSamplesRejected())
                    .samplesStored(dash.getSamplesStored())
                    .totalLabResults(dash.getTotalLabResults())
                    .pendingReviewLabResults(dash.getPendingReviewLabResults())
                    .approvedLabResults(dash.getApprovedLabResults())
                    .rejectedLabResults(dash.getRejectedLabResults())
                    .criticalLabResults(dash.getCriticalLabResults())
                    .totalAuditLogs(dash.getTotalAuditLogs())
                    .unauthorizedAccessAttempts(dash.getUnauthorizedAccessAttempts())
                    .passwordResets(dash.getPasswordResets())
                    .complianceIssues(dash.getComplianceIssues())
                    .build();
        } catch (Exception e) {
            // Keep metrics null/default on parse failure
        }

        String scopeUpper = report.getScope() != null ? report.getScope().toUpperCase() : "GLOBAL";
        if ("GLOBAL".equals(scopeUpper)) {
            protocolId = null; siteId = null; siteName = null; siteAllocationId = null; investigator = null; hospital = null;
        } else if ("PROTOCOL".equals(scopeUpper)) {
            siteId = null; siteName = null; siteAllocationId = null; investigator = null; hospital = null;
        } else if ("SITE".equals(scopeUpper)) {
            protocolId = null; siteAllocationId = null; investigator = null;
        } else if ("SITE_ALLOCATION".equals(scopeUpper)) {
            protocolId = null; siteId = null;
        }

        return ComplianceReportDto.builder()
                .reportId(report.getReportId())
                .scope(report.getScope())
                .generatedBy(generatedBy)
                .complianceStatus(complianceStatus)
                .metrics(metricsDto)
                .generatedDate(report.getGeneratedDate())
                .protocolId(protocolId)
                .siteId(siteId)
                .siteName(siteName)
                .siteAllocationId(siteAllocationId)
                .allocationId(siteAllocationId)
                .investigator(investigator)
                .hospital(hospital)
                .build();
    }

    private AuditLogDto mapAuditToDto(AuditLog auditLog) {
        return AuditLogDto.builder()
                .id(auditLog.getId())
                .action(auditLog.getAction())
                .performedBy(auditLog.getPerformedBy())
                .performedByRole(auditLog.getPerformedByRole())
                .performedAt(auditLog.getPerformedAt())
                .details(auditLog.getDetails())
                .build();
    }
}
