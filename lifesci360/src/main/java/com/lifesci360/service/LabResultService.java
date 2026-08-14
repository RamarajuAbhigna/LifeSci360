package com.lifesci360.service;

import com.lifesci360.constant.LabResultStatus;
import com.lifesci360.constant.SampleStatus;
import com.lifesci360.dto.LabResultDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.LabResult;
import com.lifesci360.model.Sample;
import com.lifesci360.model.User;
import com.lifesci360.model.Site;
import com.lifesci360.model.Protocol;
import com.lifesci360.model.Patient;
import com.lifesci360.model.SiteAllocation;
import com.lifesci360.constant.RoleName;
import com.lifesci360.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class LabResultService {
    private final LabResultRepository labResultRepository;
    private final SampleRepository sampleRepository;
    private final UserRepository userRepository;
    private final SiteRepository siteRepository;
    private final ProtocolRepository protocolRepository;
    private final PatientRepository patientRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public LabResultService(LabResultRepository labResultRepository,
                            SampleRepository sampleRepository,
                            UserRepository userRepository,
                            SiteRepository siteRepository,
                            ProtocolRepository protocolRepository,
                            PatientRepository patientRepository,
                            NotificationService notificationService,
                            AuditLogService auditLogService) {
        this.labResultRepository = labResultRepository;
        this.sampleRepository = sampleRepository;
        this.userRepository = userRepository;
        this.siteRepository = siteRepository;
        this.protocolRepository = protocolRepository;
        this.patientRepository = patientRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    // Once a result has been recorded (only possible while the sample is PROCESSING or later),
    // it must stay visible even if the sample is subsequently REJECTED — REJECTED is a terminal
    // status reachable from PROCESSING/ANALYZED, so excluding it here would permanently hide
    // already-recorded, legitimate results.
    private static final List<SampleStatus> RESULT_AVAILABLE_STATUSES = List.of(SampleStatus.PROCESSING,
            SampleStatus.ANALYZED,
            SampleStatus.STORED, SampleStatus.DISPOSED, SampleStatus.REJECTED);

    private boolean hasRole(String role) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }

    private String currentUserSiteId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
                .map(User::getAssignedSite)
                .map(Site::getSiteId)
                .orElse(null);
    }

    /**
     * Central database-driven retrieval for the list endpoints. All role scoping
     * and the
     * result-availability rule (sample ANALYZED/STORED/DISPOSED) are pushed into
     * the query:
     * <ul>
     * <li>INVESTIGATOR — results of patients they enrolled or share a protocol AND
     * site for.</li>
     * <li>LAB_TECHNICIAN — results whose sample was collected at their own assigned
     * site.</li>
     * <li>ADMIN / CTM / RESEARCH_SCIENTIST / DATA_MANAGER / REGULATORY_OFFICER — no
     * extra scoping.</li>
     * </ul>
     * The optional dimensions (status/protocolId/patientId/siteId/investigator) are
     * applied in the same query.
     */
    private List<LabResult> retrieveScoped(LabResultStatus status, String protocolId, String patientId,
                                           String siteId, String investigator) {
        List<LabResult> results;
        if (hasRole("ROLE_INVESTIGATOR")) {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            results = labResultRepository.findAccessibleForInvestigator(status, protocolId, patientId, siteId,
                    investigator, username);
        } else if (hasRole("ROLE_LAB_TECHNICIAN")) {
            String techSite = currentUserSiteId();
            if (techSite == null) {
                return List.of();
            }
            // Lab technicians are always constrained to their own site, regardless of
            // endpoint.
            results = labResultRepository.findAvailable(status, protocolId, patientId, techSite, investigator);
        } else {
            results = labResultRepository.findAvailable(status, protocolId, patientId, siteId, investigator);
        }
        return filterLabResultsByScope(results);
    }

    /**
     * Patient-level investigator access for a lab result: an investigator may only
     * access a result
     * whose sample belongs to a patient they enrolled, or a patient of a colleague
     * who shares the
     * same protocol AND same site allocation. Other roles keep their existing RBAC
     * permissions.
     */
    private void validateInvestigatorPatientAccess(Patient patient) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator
                && !com.lifesci360.security.PatientAccessPolicy.canInvestigatorAccessPatient(username, patient)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Access denied: This patient is not under your care.");
        }
    }

    private void validateInvestigatorAccess(LabResult result) {
        Patient patient = result.getSample() != null ? result.getSample().getPatient() : null;
        validateInvestigatorPatientAccess(patient);
    }

    private void validateResearchScientistAccess(LabResult result) {
        if (result == null) return;
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        if (isResearchScientist) {
            if (result.getSample() == null || result.getSample().getProtocol() == null || result.getSample().getProtocol().getCreatedBy() == null || !result.getSample().getProtocol().getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create the protocol for this lab result.");
            }
        }
    }

    private List<LabResult> filterLabResultsByScope(List<LabResult> results) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        if (isResearchScientist) {
            return results.stream()
                    .filter(r -> r.getSample() != null && r.getSample().getProtocol() != null && r.getSample().getProtocol().getCreatedBy() != null && r.getSample().getProtocol().getCreatedBy().equalsIgnoreCase(username))
                    .collect(Collectors.toList());
        }
        return results;
    }

    private Site getSampleSite(Sample sample) {
        if (sample == null) {
            return null;
        }
        if (sample.getSite() != null) {
            return sample.getSite();
        }
        if (sample.getPatient() != null && sample.getPatient().getEnrolledBy() != null) {
            User enroller = userRepository.findByUsername(sample.getPatient().getEnrolledBy()).orElse(null);
            if (enroller != null && enroller.getAssignedSite() != null) {
                return enroller.getAssignedSite();
            }
        }
        if (sample.getCollectedBy() != null) {
            User collector = userRepository.findByUsername(sample.getCollectedBy()).orElse(null);
            if (collector != null && collector.getAssignedSite() != null) {
                return collector.getAssignedSite();
            }
        }
        return null;
    }

    private void validateLabTechAccess(Sample sample) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        if (isLabTech) {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
            Site homeSite = user.getAssignedSite();
            if (homeSite == null) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Lab Technician is not assigned to any site.");
            }
            Site sampleSite = getSampleSite(sample);
            if (sampleSite == null || !sampleSite.getSiteId().equals(homeSite.getSiteId())) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: Sample does not belong to your assigned site.");
            }
        }
    }

    private void validateResultAvailability(Sample sample) {
        if (!RESULT_AVAILABLE_STATUSES.contains(sample.getStatus())) {
            throw new com.lifesci360.exception.BadRequestException("Lab results are not available for samples in status: " + sample.getStatus());
        }
    }

    private boolean isResultAvailable(Sample sample) {
        return RESULT_AVAILABLE_STATUSES.contains(sample.getStatus());
    }

    @Transactional
    public LabResultDto addResult(LabResultDto dto) {
        log.info("addResult: Recording new laboratory test result for sample ID: {}", dto.getSampleId());
        Sample sample = sampleRepository.findById(dto.getSampleId())
                .orElseThrow(() -> new ResourceNotFoundException("Sample not found: " + dto.getSampleId()));
        if (sample.getProtocol() == null) {
            log.warn("addResult failed: Sample is not linked to any study.");
            throw new org.springframework.security.access.AccessDeniedException(
                    "Access denied: Sample is not linked to any study.");
        }
        validateInvestigatorPatientAccess(sample.getPatient());
        validateLabTechAccess(sample);

        SampleStatus sampleStatus = sample.getStatus();
        if (SampleStatus.REJECTED == sampleStatus || SampleStatus.DISPOSED == sampleStatus) {
            log.warn("addResult failed: Sample status is {}.", sampleStatus);
            throw new com.lifesci360.exception.BadRequestException("Cannot add lab result: Sample is " + sampleStatus + ".");
        }
        List<SampleStatus> validResultEntryStatuses = List.of(SampleStatus.PROCESSING, SampleStatus.ANALYZED, SampleStatus.STORED);
        if (!validResultEntryStatuses.contains(sampleStatus)) {
            log.warn("addResult failed: Sample status is not valid for result entry. Current status: {}", sampleStatus);
            throw new com.lifesci360.exception.BadRequestException(
                    "Lab results can only be entered for samples in PROCESSING, ANALYZED, or STORED status (current status: "
                            + sampleStatus + ").");
        }

        if (dto.getTestType() != null
                && labResultRepository.existsBySampleSampleIdAndTestTypeIgnoreCase(sample.getSampleId(), dto.getTestType())) {
            log.warn("addResult failed: Test type {} already recorded for sample {}.", dto.getTestType(), sample.getSampleId());
            throw new com.lifesci360.exception.BadRequestException(
                    "A lab result for test type '" + dto.getTestType() + "' has already been added for sample " + sample.getSampleId() + ".");
        }

        // Get currently authenticated username
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();

        LabResult result = LabResult.builder()
                .sample(sample)
                .testType(dto.getTestType())
                .resultValue(dto.getResultValue())
                // Always server-set — never trust a client-supplied result date.
                .resultDate(java.time.LocalDateTime.now())
                .status(LabResultStatus.PENDING)
                .remarks(dto.getRemarks())
                .severity(dto.getSeverity() != null ? dto.getSeverity() : com.lifesci360.constant.Severity.NORMAL)
                .recordedBy(currentUsername)
                .build();

        LabResult saved = labResultRepository.save(result);
        log.info("addResult: Saved lab result ID: {} for sample: {}", saved.getResultId(), dto.getSampleId());
        auditLogService.log("LAB_RESULT_ADD",
                "Added lab result testType=" + saved.getTestType() + " for sampleId=" + dto.getSampleId());

        sendLabResultNotification(saved, "recorded");
        checkAndEscalateCriticalResult(saved);

        log.info("addResult: Lab result recorded successfully with ID: {}", saved.getResultId());
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public LabResultDto getResultById(String id) {
        LabResult result = labResultRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lab result not found: " + id));
        validateInvestigatorAccess(result);
        validateLabTechAccess(result.getSample());
        validateResearchScientistAccess(result);
        validateResultAvailability(result.getSample());
        return mapToDto(result);
    }

    @Transactional(readOnly = true)
    public List<LabResultDto> getResultsBySample(String sampleId) {
        Sample sample = sampleRepository.findById(sampleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sample not found: " + sampleId));

        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));

        if (isInvestigator) {
            validateInvestigatorPatientAccess(sample.getPatient());
        }
        if (isLabTech) {
            validateLabTechAccess(sample);
        }
        if (!isResultAvailable(sample)) {
            return java.util.Collections.emptyList();
        }
        List<LabResult> results = labResultRepository.findBySampleSampleId(sampleId);
        results = filterLabResultsByScope(results);
        return results.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LabResultDto> getResultsByStatus(LabResultStatus status) {
        return retrieveScoped(status, null, null, null, null)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LabResultDto> getResultsByProtocol(String protocolId) {
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + protocolId));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        if (hasRole("ROLE_INVESTIGATOR")
                && !com.lifesci360.security.PatientAccessPolicy.isInvestigatorAllocatedToProtocol(username, protocol)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Access denied: You are not the assigned investigator for this protocol.");
        }
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        if (isResearchScientist) {
            if (protocol.getCreatedBy() == null || !protocol.getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create this protocol.");
            }
        }
        return retrieveScoped(null, protocolId, null, null, null)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LabResultDto> getResultsByPatient(String patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));

        if (hasRole("ROLE_INVESTIGATOR")) {
            validateInvestigatorPatientAccess(patient);
        }
        if (hasRole("ROLE_LAB_TECHNICIAN")) {
            String techSiteId = currentUserSiteId();
            if (techSiteId == null) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: You do not have permission to access data for this patient.");
            }
            User enroller = userRepository.findByUsername(patient.getEnrolledBy()).orElse(null);
            if (enroller == null || enroller.getAssignedSite() == null
                    || !enroller.getAssignedSite().getSiteId().equalsIgnoreCase(techSiteId)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: You do not have permission to access data for this patient.");
            }
        }
        return retrieveScoped(null, null, patientId, null, null)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LabResultDto> getResultsBySite(String siteId) {
        siteRepository.findById(siteId)
                .orElseThrow(() -> new ResourceNotFoundException("Site not found: " + siteId));

        if (hasRole("ROLE_INVESTIGATOR") || hasRole("ROLE_LAB_TECHNICIAN")) {
            String homeSiteId = currentUserSiteId();
            if (homeSiteId == null || !homeSiteId.equalsIgnoreCase(siteId)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: You do not belong to this site.");
            }
        }
        return retrieveScoped(null, null, null, siteId, null)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LabResultDto> getResultsByInvestigator(String investigator) {
        User target = userRepository.findByUsername(investigator)
                .or(() -> userRepository.findById(investigator))
                .orElseThrow(() -> new ResourceNotFoundException("Investigator not found: " + investigator));

        if (hasRole("ROLE_INVESTIGATOR")) {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            if (!target.getUsername().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: You can only retrieve your own lab results.");
            }
        }

        if (hasRole("ROLE_LAB_TECHNICIAN")) {
            String techSiteId = currentUserSiteId();
            if (techSiteId == null) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "You are not authorized to access Lab Results for this Investigator.");
            }
            Site investigatorSite = target.getAssignedSite();
            if (investigatorSite == null || !investigatorSite.getSiteId().equalsIgnoreCase(techSiteId)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "You are not authorized to access Lab Results for this Investigator.");
            }
        }

        return retrieveScoped(null, null, null, null, target.getUsername())
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public LabResultDto reviewResult(String id, LabResultStatus status, String remarks) {
        log.info("reviewResult: Reviewing lab result ID: {} to status: {}", id, status);
        return reviewResult(id, status, remarks, null);
    }

    @Transactional
    public LabResultDto reviewResult(String id, LabResultStatus status, String remarks,
                                     com.lifesci360.constant.Severity severity) {
        log.info("reviewResult: Reviewing lab result ID: {} to status: {}, remarks: {}, severity: {}", id, status, remarks, severity);
        LabResult result = labResultRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lab result not found: " + id));

        boolean isCtm = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLINICAL_TRIAL_MANAGER"));
        if (isCtm) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied: Clinical Trial Managers are not permitted to review lab results.");
        }

        validateResearchScientistAccess(result);
        validateInvestigatorAccess(result);
        validateLabTechAccess(result.getSample());
        validateResultAvailability(result.getSample());

        result.setStatus(status);
        if (remarks != null)
            result.setRemarks(remarks);
        if (severity != null)
            result.setSeverity(severity);

        LabResult reviewed = labResultRepository.save(result);
        log.info("reviewResult: Saved lab result ID: {} after review with status: {}", reviewed.getResultId(), reviewed.getStatus());
        auditLogService.log("LAB_RESULT_REVIEW",
                "Lab result ID=" + id + " reviewed, status set to " + status
                        + (severity != null ? ", severity set to " + severity : ""));

        checkAndEscalateCriticalResult(reviewed);

        log.info("reviewResult: Successfully processed review for lab result ID: {}", reviewed.getResultId());
        return mapToDto(reviewed);
    }

    private LabResultDto mapToDto(LabResult r) {
        String createdBy = null;
        if (r.getSample() != null && r.getSample().getProtocol() != null) {
            createdBy = r.getSample().getProtocol().getCreatedBy();
        }
        return LabResultDto.builder()
                .resultId(r.getResultId())
                .sampleId(r.getSample() != null ? r.getSample().getSampleId() : null)
                .testType(r.getTestType())
                .resultValue(r.getResultValue())
                .resultDate(r.getResultDate())
                .status(r.getStatus())
                .remarks(r.getRemarks())
                .severity(r.getSeverity())
                .protocolCreatedBy(createdBy)
                .recordedBy(r.getRecordedBy())
                .build();
    }

    private boolean isCritical(LabResult result) {
        return result.getSeverity() == com.lifesci360.constant.Severity.CRITICAL;
    }

    private void checkAndEscalateCriticalResult(LabResult result) {
        if (result.getSeverity() == com.lifesci360.constant.Severity.CRITICAL || result.getSeverity() == com.lifesci360.constant.Severity.ABNORMAL) {
            String severityName = result.getSeverity().name();

            Sample sample = result.getSample();
            if (sample != null && sample.getSampleId() != null) {
                sample = sampleRepository.findById(sample.getSampleId()).orElse(sample);
            }

            String sampleId = sample != null ? sample.getSampleId() : "N/A";
            String title = severityName + " LAB RESULT: Sample " + sampleId;
            String criticalMsg = severityName + " FINDING: " + severityName.toLowerCase() + " lab result detected for Sample ID "
                    + sampleId
                    + " (Test: " + result.getTestType() + "). Value: " + result.getResultValue() + ", Remarks: "
                    + result.getRemarks();
            String category = result.getSeverity() == com.lifesci360.constant.Severity.CRITICAL ? "CRITICAL" : "WARNING";

            // 1. Notify Research Scientist
            if (sample != null && sample.getProtocol() != null && sample.getProtocol().getCreatedBy() != null) {
                User researchScientist = userRepository.findByUsername(sample.getProtocol().getCreatedBy()).orElse(null);
                if (researchScientist != null) {
                    notificationService.sendNotificationToUser(researchScientist, title, criticalMsg, category);
                }
            }

            // 2. Notify Clinical Trial Managers (for Critical)
            if (result.getSeverity() == com.lifesci360.constant.Severity.CRITICAL) {
                notificationService.sendNotificationToRole(RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, criticalMsg, category);
            }

            // 3. Notify Investigator
            if (sample != null && sample.getPatient() != null && sample.getPatient().getEnrolledBy() != null) {
                User investigator = userRepository.findByUsername(sample.getPatient().getEnrolledBy()).orElse(null);
                if (investigator != null) {
                    notificationService.sendNotificationToUser(investigator, title, criticalMsg, category);
                }
            } else if (sample != null && sample.getProtocol() != null && sample.getProtocol().getAllocations() != null) {
                for (SiteAllocation alloc : sample.getProtocol().getAllocations()) {
                    if (alloc.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE && alloc.getInvestigator() != null) {
                        notificationService.sendNotificationToUser(alloc.getInvestigator(), title, criticalMsg, category);
                    }
                }
            }

            auditLogService.log("CRITICAL_LAB_RESULT",
                    severityName + " lab result flagged for Result ID " + result.getResultId());
        }
    }

    private void sendLabResultNotification(LabResult result, String action) {
    }
}