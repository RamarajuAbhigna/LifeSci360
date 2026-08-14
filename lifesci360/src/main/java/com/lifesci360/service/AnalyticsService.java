package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.InvestigatorPerformanceDto;
import com.lifesci360.dto.KPIReportDto;
import com.lifesci360.dto.KPISummaryDto;
import com.lifesci360.dto.ProtocolProgressDto;
import com.lifesci360.dto.SitePerformanceDto;
import com.lifesci360.dto.StudyProgressDashboardDto;
import com.lifesci360.dto.TrendDataDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * Computes operational KPI/analytics metrics for a given scope (GLOBAL, PROTOCOL,
 * SITE or SITE_ALLOCATION) and manages saved KPI reports.
 */
@Service
@Slf4j
public class AnalyticsService {

    // The Protocol entity has no per-study enrollment target field, so enrollment
    // rate is measured against a fixed assumption: each protocol aims to enrol this
    // many patients. Purely a placeholder for the KPI — not real per-study data.
    private static final int DEFAULT_ENROLLMENT_TARGET_PER_PROTOCOL = 50;

    private final KPIReportRepository kpiReportRepository;
    private final ProtocolRepository protocolRepository;
    private final PatientRepository patientRepository;
    private final SampleRepository sampleRepository;
    private final VisitRepository visitRepository;
    private final LabResultRepository labResultRepository;
    private final UserRepository userRepository;
    private final SiteRepository siteRepository;
    private final SiteAllocationRepository siteAllocationRepository;
    private final AuditLogService auditLogService;

    public AnalyticsService(KPIReportRepository kpiReportRepository,
            ProtocolRepository protocolRepository,
            PatientRepository patientRepository,
            SampleRepository sampleRepository,
            VisitRepository visitRepository,
            LabResultRepository labResultRepository,
            UserRepository userRepository,
            SiteRepository siteRepository,
            SiteAllocationRepository siteAllocationRepository,
            AuditLogService auditLogService) {
        this.kpiReportRepository = kpiReportRepository;
        this.protocolRepository = protocolRepository;
        this.patientRepository = patientRepository;
        this.sampleRepository = sampleRepository;
        this.visitRepository = visitRepository;
        this.labResultRepository = labResultRepository;
        this.userRepository = userRepository;
        this.siteRepository = siteRepository;
        this.siteAllocationRepository = siteAllocationRepository;
        this.auditLogService = auditLogService;
    }

    // ---------------------------------------------------------------------
    // Study progress dashboard (no scope — always system-wide)
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public StudyProgressDashboardDto getStudyProgressDashboard() {
        long active = protocolRepository.findByStatus(ProtocolStatus.ACTIVE).size();
        long completed = protocolRepository.findByStatus(ProtocolStatus.COMPLETED).size();
        long suspended = protocolRepository.findByStatus(ProtocolStatus.SUSPENDED).size();

        List<Patient> allPatients = patientRepository.findAll();
        Map<String, User> userCache = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUsername, u -> u, (u1, u2) -> u1));

        Map<String, Long> performance = new HashMap<>();
        for (Patient p : allPatients) {
            if (p.getEnrolledBy() == null) continue;
            User user = userCache.get(p.getEnrolledBy());
            if (user != null && user.getAssignedSite() != null) {
                performance.merge(user.getAssignedSite().getName(), 1L, Long::sum);
            }
        }

        return StudyProgressDashboardDto.builder()
                .activeStudies(active)
                .completedStudies(completed)
                .suspendedStudies(suspended)
                .sitePerformance(performance)
                .build();
    }

    // ---------------------------------------------------------------------
    // Scope resolution — same approach as ComplianceService
    // ---------------------------------------------------------------------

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

    private ScopeContext resolveScope(String scope, String protocolId, String siteId, String siteAllocationId) {
        // No scope provided (e.g. the dashboard's initial load) defaults to GLOBAL
        // rather than failing the request.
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

    private boolean isAtSite(Map<String, User> userCache, String username, String siteId) {
        if (username == null || siteId == null) return false;
        User u = userCache.get(username);
        return u != null && u.getAssignedSite() != null && u.getAssignedSite().getSiteId().equalsIgnoreCase(siteId);
    }

    private boolean isAllocationInvestigator(SiteAllocation allocation, String username) {
        return allocation != null && allocation.getInvestigator() != null && username != null
                && username.equalsIgnoreCase(allocation.getInvestigator().getUsername());
    }

    // ---------------------------------------------------------------------
    // Filtering — one direct rule per scope, per entity type (mirrors ComplianceService)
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

    // ---------------------------------------------------------------------
    // KPI summary
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public KPISummaryDto getKPISummary(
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

        if (protocols.isEmpty() && patients.isEmpty() && samples.isEmpty() && visits.isEmpty() && labResults.isEmpty()) {
            return KPISummaryDto.builder()
                    .scope(ctx.scopeUpper)
                    .complianceScore(0.0)
                    .enrollmentRate(0.0)
                    .message("No data available for the selected scope.")
                    .build();
        }

        // Study summary
        long totalProt = protocols.size();
        long activeStudiesCount = protocols.stream().filter(p -> p.getStatus() == ProtocolStatus.ACTIVE).count();
        long completedStudiesCount = protocols.stream().filter(p -> p.getStatus() == ProtocolStatus.COMPLETED).count();

        Set<String> siteIds = protocols.stream()
                .flatMap(p -> p.getAllocations().stream())
                .filter(a -> a.getSite() != null)
                .map(a -> a.getSite().getSiteId())
                .collect(Collectors.toSet());
        long totalSitesCount = siteIds.size();

        Set<String> investigatorUsernames = protocols.stream()
                .flatMap(p -> p.getAllocations().stream())
                .filter(a -> a.getInvestigator() != null)
                .map(a -> a.getInvestigator().getUsername())
                .collect(Collectors.toSet());
        long totalInvestigatorsCount = investigatorUsernames.size();

        // Enrollment analytics
        long patientsEnrolledCount = patients.stream()
                .filter(p -> p.getEnrollmentStatus() == PatientStatus.ENROLLED || p.getEnrollmentStatus() == PatientStatus.ACTIVE)
                .count();
        long enrollmentTargetCount = totalProt * DEFAULT_ENROLLMENT_TARGET_PER_PROTOCOL;
        double enrollmentPercentageValue = (enrollmentTargetCount == 0) ? 100.0 : (patientsEnrolledCount * 100.0) / enrollmentTargetCount;
        double averageEnrollmentPerSiteValue = (totalSitesCount == 0) ? 0.0 : (double) patientsEnrolledCount / totalSitesCount;

        // Site performance breakdown
        List<SitePerformanceDto> sitePerformanceList = new ArrayList<>();
        for (Site s : siteRepository.findAll()) {
            if (ctx.siteId != null && !s.getSiteId().equalsIgnoreCase(ctx.siteId)) continue;
            String currentSiteId = s.getSiteId();
            long sitePatients = patients.stream().filter(p -> isAtSite(userCache, p.getEnrolledBy(), currentSiteId)).count();
            long siteSamples = samples.stream().filter(sm -> isAtSite(userCache, sm.getCollectedBy(), currentSiteId)).count();
            List<Visit> siteVisits = visits.stream()
                    .filter(v -> v.getPatient() != null && isAtSite(userCache, v.getPatient().getEnrolledBy(), currentSiteId))
                    .collect(Collectors.toList());
            long siteCompletedVisits = siteVisits.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
            double completionRate = siteVisits.isEmpty() ? 0.0 : (siteCompletedVisits * 100.0) / siteVisits.size();

            if (sitePatients > 0 || siteSamples > 0 || !siteVisits.isEmpty()) {
                sitePerformanceList.add(SitePerformanceDto.builder()
                        .siteName(s.getName())
                        .patientsCount(sitePatients)
                        .samplesCount(siteSamples)
                        .completionRate(Math.round(completionRate * 10.0) / 10.0)
                        .build());
            }
        }

        // Investigator performance breakdown
        List<InvestigatorPerformanceDto> investigatorPerformanceList = new ArrayList<>();
        for (User u : userRepository.findAll()) {
            boolean isInvestigator = u.getRole() != null && u.getRole().getName() == com.lifesci360.constant.RoleName.ROLE_INVESTIGATOR;
            if (!isInvestigator) continue;
            if (!blank(investigator) && !u.getUsername().equalsIgnoreCase(investigator) && !u.getId().equalsIgnoreCase(investigator)) continue;

            long invPatients = patients.stream().filter(p -> u.getUsername().equalsIgnoreCase(p.getEnrolledBy())).count();
            long invVisits = visits.stream().filter(v -> v.getPatient() != null && u.getUsername().equalsIgnoreCase(v.getPatient().getEnrolledBy())).count();
            long invSamples = samples.stream().filter(sm -> u.getUsername().equalsIgnoreCase(sm.getCollectedBy())).count();

            if (invPatients > 0 || invVisits > 0 || invSamples > 0) {
                investigatorPerformanceList.add(InvestigatorPerformanceDto.builder()
                        .investigatorName(u.getFirstName() != null ? u.getFirstName() + " " + (u.getLastName() != null ? u.getLastName() : "") : u.getUsername())
                        .patientsCount(invPatients)
                        .visitsCount(invVisits)
                        .samplesCount(invSamples)
                        .build());
            }
        }

        // Sample analytics
        long totalSamplesCount = samples.size();
        long samplesProcessingCount = samples.stream().filter(s -> s.getStatus() == SampleStatus.PROCESSING).count();
        long samplesAnalyzedCount = samples.stream().filter(s -> s.getStatus() == SampleStatus.ANALYZED).count();
        long samplesStoredCount = samples.stream().filter(s -> s.getStatus() == SampleStatus.STORED).count();
        long samplesRejectedCount = samples.stream().filter(s -> s.getStatus() == SampleStatus.REJECTED).count();

        // Lab analytics
        long totalLabResultsCount = labResults.size();
        long labResultsNormalCount = labResults.stream().filter(r -> r.getSeverity() == Severity.NORMAL).count();
        long labResultsAbnormalCount = labResults.stream().filter(r -> r.getSeverity() == Severity.ABNORMAL).count();
        long labResultsCriticalCount = labResults.stream().filter(r -> r.getSeverity() == Severity.CRITICAL).count();

        // Visit analytics
        long totalVisitsCount = visits.size();
        long visitsCompletedCount = visits.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
        long visitsMissedCount = visits.stream().filter(v -> v.getStatus() == VisitStatus.MISSED).count();
        long visitsRescheduledCount = visits.stream().filter(v -> v.getStatus() == VisitStatus.RESCHEDULED).count();
        long overdueVisits = visits.stream()
                .filter(v -> (v.getStatus() == VisitStatus.SCHEDULED || v.getStatus() == VisitStatus.RESCHEDULED)
                        && v.getVisitDate() != null && v.getVisitDate().isBefore(LocalDate.now()))
                .count();

        // Protocol progress (% of visits completed per protocol)
        List<ProtocolProgressDto> protocolProgressList = new ArrayList<>();
        Map<String, List<Visit>> visitsByProtocol = visits.stream()
                .filter(v -> v.getProtocol() != null)
                .collect(Collectors.groupingBy(v -> v.getProtocol().getProtocolId()));
        for (Protocol p : protocols) {
            List<Visit> pVisits = visitsByProtocol.getOrDefault(p.getProtocolId(), Collections.emptyList());
            long pCompleted = pVisits.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
            double progress = pVisits.isEmpty() ? 0.0 : (pCompleted * 100.0) / pVisits.size();
            protocolProgressList.add(ProtocolProgressDto.builder()
                    .protocolId(p.getProtocolId())
                    .protocolTitle(p.getTitle())
                    .progress(Math.round(progress * 10.0) / 10.0)
                    .build());
        }

        // Basic rates
        double sampleRate = (totalSamplesCount == 0) ? 0.0 : (samplesAnalyzedCount + samplesStoredCount) * 100.0 / totalSamplesCount;
        double visitCompletionRate = (totalVisitsCount == 0) ? 0.0 : visitsCompletedCount * 100.0 / totalVisitsCount;
        double complianceScore = (visitsCompletedCount + visitsMissedCount + overdueVisits == 0) ? 100.0
                : (visitsCompletedCount * 100.0) / (visitsCompletedCount + visitsMissedCount + overdueVisits);

        double totalTurnaroundHours = 0.0;
        long timedResultsCount = 0;
        for (LabResult r : labResults) {
            if (r.getResultDate() != null && r.getSample() != null && r.getSample().getCollectedDate() != null) {
                LocalDateTime collectedTime = r.getSample().getCollectedDate().atStartOfDay();
                if (r.getResultDate().isAfter(collectedTime)) {
                    Duration duration = Duration.between(collectedTime, r.getResultDate());
                    totalTurnaroundHours += duration.toMinutes() / 60.0;
                    timedResultsCount++;
                }
            }
        }
        double avgTurnaround = (timedResultsCount == 0) ? 0.0 : totalTurnaroundHours / timedResultsCount;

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

        return KPISummaryDto.builder()
                .enrollmentRate(Math.round(enrollmentPercentageValue * 10.0) / 10.0)
                .sampleProcessingRate(Math.round(sampleRate * 10.0) / 10.0)
                .visitCompletionRate(Math.round(visitCompletionRate * 10.0) / 10.0)
                .complianceScore(Math.round(complianceScore * 10.0) / 10.0)
                .labResultTurnaroundTime(Math.round(avgTurnaround * 10.0) / 10.0)
                .scope(ctx.scopeUpper)
                .totalProtocols(totalProt)
                .activeStudies(activeStudiesCount)
                .completedStudies(completedStudiesCount)
                .totalSites(totalSitesCount)
                .totalInvestigators(totalInvestigatorsCount)
                .patientsEnrolled(patientsEnrolledCount)
                .enrollmentTarget(enrollmentTargetCount)
                .enrollmentPercentage(Math.round(enrollmentPercentageValue * 10.0) / 10.0)
                .averageEnrollmentPerSite(Math.round(averageEnrollmentPerSiteValue * 10.0) / 10.0)
                .sitePerformanceList(sitePerformanceList)
                .investigatorPerformanceList(investigatorPerformanceList)
                .totalSamples(totalSamplesCount)
                .samplesProcessing(samplesProcessingCount)
                .samplesAnalyzed(samplesAnalyzedCount)
                .samplesStored(samplesStoredCount)
                .samplesRejected(samplesRejectedCount)
                .totalLabResults(totalLabResultsCount)
                .labResultsNormal(labResultsNormalCount)
                .labResultsAbnormal(labResultsAbnormalCount)
                .labResultsCritical(labResultsCriticalCount)
                .totalVisits(totalVisitsCount)
                .visitsCompleted(visitsCompletedCount)
                .visitsMissed(visitsMissedCount)
                .visitsRescheduled(visitsRescheduledCount)
                .protocolProgressList(protocolProgressList)
                .criticalResultsCount(labResultsCriticalCount)
                .siteName(siteName)
                .investigator(investigatorName)
                .hospital(hospitalName)
                .protocolId(ctx.protocolId)
                .siteId(ctx.siteId)
                .siteAllocationId(ctx.allocation != null ? ctx.allocation.getAllocationId() : null)
                .build();
    }

    // ---------------------------------------------------------------------
    // Trend data (month-by-month, system-wide)
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public TrendDataDto getTrendData() {
        String[] monthNames = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec" };

        Map<String, Long> enrollMap = new LinkedHashMap<>();
        Map<String, Long> sampleMap = new LinkedHashMap<>();
        Map<String, Long> visitMap = new LinkedHashMap<>();
        Map<String, List<Visit>> visitsByMonth = new LinkedHashMap<>();
        for (String m : monthNames) {
            enrollMap.put(m, 0L);
            sampleMap.put(m, 0L);
            visitMap.put(m, 0L);
            visitsByMonth.put(m, new ArrayList<>());
        }

        for (Patient p : patientRepository.findAll()) {
            if (p.getEnrolledDate() == null) continue;
            String month = p.getEnrolledDate().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            enrollMap.computeIfPresent(month, (k, v) -> v + 1);
        }

        for (Sample s : sampleRepository.findAll()) {
            if (s.getCollectedDate() == null) continue;
            String month = s.getCollectedDate().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            sampleMap.computeIfPresent(month, (k, v) -> v + 1);
        }

        for (Visit v : visitRepository.findAll()) {
            if (v.getVisitDate() == null) continue;
            String month = v.getVisitDate().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            if (visitMap.containsKey(month)) {
                visitMap.put(month, visitMap.get(month) + 1);
                visitsByMonth.get(month).add(v);
            }
        }

        List<Map<String, Object>> enrollList = new ArrayList<>();
        List<Map<String, Object>> sampleList = new ArrayList<>();
        List<Map<String, Object>> visitList = new ArrayList<>();
        List<Map<String, Object>> complianceList = new ArrayList<>();

        for (String m : monthNames) {
            enrollList.add(Map.of("month", m, "enrollments", enrollMap.get(m)));
            sampleList.add(Map.of("month", m, "samples", sampleMap.get(m)));
            visitList.add(Map.of("month", m, "visits", visitMap.get(m)));

            List<Visit> monthVisits = visitsByMonth.get(m);
            long completed = monthVisits.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
            long missed = monthVisits.stream().filter(v -> v.getStatus() == VisitStatus.MISSED).count();
            double score = (completed + missed == 0) ? 100.0 : (completed * 100.0) / (completed + missed);
            complianceList.add(Map.of("month", m, "compliance", Math.round(score * 10.0) / 10.0));
        }

        return TrendDataDto.builder()
                .enrollmentTrends(enrollList)
                .sampleTrends(sampleList)
                .visitTrends(visitList)
                .complianceTrends(complianceList)
                .build();
    }

    // ---------------------------------------------------------------------
    // Reports
    // ---------------------------------------------------------------------

    @Transactional
    public KPIReportDto createReport(
            String scope, String protocolId, String siteId, String siteAllocationId,
            String investigator, String researchScientist, String patientId,
            LocalDateTime startDate, LocalDateTime endDate, String status) {

        KPISummaryDto kpi = getKPISummary(scope, protocolId, siteId, siteAllocationId, investigator,
                researchScientist, patientId, startDate, endDate, status);

        String username = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getName() : "SYSTEM";

        kpi.setGeneratedBy(username);
        kpi.setGeneratedDate(LocalDateTime.now());

        String metricsJson;
        try {
            metricsJson = new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                    .writeValueAsString(kpi);
        } catch (Exception e) {
            metricsJson = "{}";
        }

        KPIReport report = KPIReport.builder()
                .scope(kpi.getScope())
                .metrics(metricsJson)
                .generatedDate(LocalDateTime.now())
                .build();

        KPIReport saved = kpiReportRepository.save(report);
        auditLogService.log("KPI_REPORT_CREATE", "Generated KPI report for scope=" + kpi.getScope() + " (ID: " + saved.getReportId() + ")");
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public KPIReportDto getReportById(String id) {
        KPIReport report = kpiReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("KPI report not found with ID: " + id));
        return mapToDto(report);
    }

    @Transactional(readOnly = true)
    public List<KPIReportDto> searchReports(String scope) {
        List<KPIReport> reports = kpiReportRepository.findAllByOrderByGeneratedDateDesc();
        if (!blank(scope)) {
            reports = reports.stream()
                    .filter(r -> r.getScope().equalsIgnoreCase(scope.trim()))
                    .collect(Collectors.toList());
        }
        return reports.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public String exportReportCsv(String id) {
        KPIReport report = kpiReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("KPI report not found with ID: " + id));

        KPISummaryDto kpi;
        try {
            kpi = new com.fasterxml.jackson.databind.ObjectMapper().readValue(report.getMetrics(), KPISummaryDto.class);
        } catch (Exception e) {
            kpi = KPISummaryDto.builder().build();
        }

        StringBuilder csv = new StringBuilder();
        csv.append("ReportID,Scope,GeneratedDate,EnrollmentRate,SampleProcessingRate,VisitCompletionRate,ComplianceScore,LabResultTurnaroundTime\n");
        csv.append(report.getReportId()).append(",")
                .append(report.getScope()).append(",")
                .append(report.getGeneratedDate()).append(",")
                .append(kpi.getEnrollmentRate()).append(",")
                .append(kpi.getSampleProcessingRate()).append(",")
                .append(kpi.getVisitCompletionRate()).append(",")
                .append(kpi.getComplianceScore()).append(",")
                .append(kpi.getLabResultTurnaroundTime()).append("\n");

        return csv.toString();
    }

    private KPIReportDto mapToDto(KPIReport report) {
        String generatedBy = "SYSTEM";
        KPISummaryDto kpi = null;

        String protocolId = null;
        String siteId = null;
        String siteName = null;
        String siteAllocationId = null;
        String investigator = null;
        String hospital = null;

        try {
            kpi = new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                    .readValue(report.getMetrics(), KPISummaryDto.class);
            generatedBy = kpi.getGeneratedBy();
            protocolId = kpi.getProtocolId();
            siteId = kpi.getSiteId();
            siteName = kpi.getSiteName();
            siteAllocationId = kpi.getSiteAllocationId();
            investigator = kpi.getInvestigator();
            hospital = kpi.getHospital();
        } catch (Exception e) {
            // Keep null/default on parse failure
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

        return KPIReportDto.builder()
                .reportId(report.getReportId())
                .scope(report.getScope())
                .generatedBy(generatedBy)
                .metrics(kpi)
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
}
