package com.lifesci360.service;

import com.lifesci360.constant.SampleStatus;
import com.lifesci360.constant.PatientStatus;
import com.lifesci360.dto.SampleDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.constant.RoleName;
import com.lifesci360.repository.PatientRepository;
import com.lifesci360.repository.ProtocolRepository;
import com.lifesci360.repository.SampleRepository;
import com.lifesci360.repository.UserRepository;
import com.lifesci360.repository.SiteRepository;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class SampleService {
    private final SampleRepository sampleRepository;
    private final ProtocolRepository protocolRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final SiteRepository siteRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public SampleService(SampleRepository sampleRepository,
                         ProtocolRepository protocolRepository,
                         PatientRepository patientRepository,
                         UserRepository userRepository,
                         SiteRepository siteRepository,
                         NotificationService notificationService,
                         AuditLogService auditLogService) {
        this.sampleRepository = sampleRepository;
        this.protocolRepository = protocolRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.siteRepository = siteRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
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
                throw new org.springframework.security.access.AccessDeniedException("Lab Technician is not assigned to any site.");
            }

            Site sampleSite = sample.getSite() != null ? sample.getSite() : getSampleSite(sample);

            if (sampleSite == null || !sampleSite.getSiteId().equals(homeSite.getSiteId())) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: Sample does not belong to your assigned site.");
            }
        }
    }

    private void validateInvestigatorPatientAccess(Patient patient) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator) {
            if (patient == null || !com.lifesci360.security.PatientAccessPolicy.canInvestigatorAccessPatient(username, patient)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: This patient is not under your care.");
            }
        }
    }

    private void validateInvestigatorAccess(Sample sample) {
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator) {
            if (sample == null || sample.getPatient() == null) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: Sample does not have an assigned patient.");
            }
            validateInvestigatorPatientAccess(sample.getPatient());
        }
    }

    private void validateResearchScientistAccess(Sample sample) {
        if (sample == null) return;
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        if (isResearchScientist) {
            if (sample.getProtocol() == null || sample.getProtocol().getCreatedBy() == null || !sample.getProtocol().getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create the protocol for this sample.");
            }
        }
    }

    private List<Sample> filterSamplesByScope(List<Sample> samples) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        if (isResearchScientist) {
            return samples.stream()
                    .filter(s -> s.getProtocol() != null && s.getProtocol().getCreatedBy() != null && s.getProtocol().getCreatedBy().equalsIgnoreCase(username))
                    .collect(Collectors.toList());
        }
        return samples;
    }

    public static final int COLLECTION_MAX_AGE_DAYS = 2;

    @Transactional
    public SampleDto registerSample(SampleDto dto) {
        log.info("registerSample: Registering new sample for patient: {} and protocol: {}", dto.getPatientId(), dto.getProtocolId());
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));

        if (!isInvestigator) {
            log.warn("registerSample failed: Only Investigators are allowed to create samples.");
            throw new org.springframework.security.access.AccessDeniedException("Only Investigators are allowed to create samples.");
        }

        if (dto.getStatus() != null) {
            log.warn("registerSample failed: Sample status must not be set during creation.");
            throw new BadRequestException("Sample status must not be set during sample creation.");
        }
        if (dto.getCollectedBy() != null) {
            log.warn("registerSample failed: Sample collectedBy must not be set during creation.");
            throw new BadRequestException("Sample collectedBy must not be set during sample creation.");
        }
        if (dto.getCollectedDate() != null) {
            log.warn("registerSample failed: Sample collection date must not be set during creation.");
            throw new BadRequestException("Sample collection date must not be set during sample creation.");
        }

        Protocol protocol = protocolRepository.findById(dto.getProtocolId())
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + dto.getProtocolId()));

        if (protocol.getStatus() != com.lifesci360.constant.ProtocolStatus.ACTIVE) {
            log.warn("registerSample failed: Protocol is not active: {}", protocol.getStatus());
            throw new BadRequestException("Protocol is not active: " + protocol.getStatus());
        }

        LocalDate today = LocalDate.now();
        LocalDate start = protocol.getStartDate();
        LocalDate end = protocol.getEndDate();
        if (start != null && today.isBefore(start)) {
            log.warn("registerSample failed: Sample creation date cannot be before protocol start date.");
            throw new BadRequestException("Sample creation date cannot be before the protocol start date.");
        }
        if (end != null && today.isAfter(end)) {
            log.warn("registerSample failed: Sample creation date cannot be after protocol end date.");
            throw new BadRequestException("Sample creation date cannot be after the protocol end date.");
        }

        Patient patient = patientRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + dto.getPatientId()));

        validateInvestigatorPatientAccess(patient);

        User enroller = userRepository.findByUsername(patient.getEnrolledBy())
                .orElseThrow(() -> new ResourceNotFoundException("Enrolling investigator not found: " + patient.getEnrolledBy()));

        Site patientSite = enroller.getAssignedSite();
        if (patientSite == null) {
            log.warn("registerSample failed: Enrolling investigator has no assigned site.");
            throw new BadRequestException("Enrolling investigator has no assigned site.");
        }

        boolean isAllocated = protocol.getAllocations().stream()
                .anyMatch(a -> a.getInvestigator() != null
                        && a.getInvestigator().getUsername().equalsIgnoreCase(username)
                        && a.getSite() != null
                        && a.getSite().getSiteId().equals(patientSite.getSiteId())
                        && a.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE);
        if (!isAllocated) {
            log.warn("registerSample failed: Investigator is not assigned to Protocol {} and Site {}.", protocol.getProtocolId(), patientSite.getSiteId());
            throw new org.springframework.security.access.AccessDeniedException("Access denied: You are not assigned to this Protocol and Site.");
        }

        List<PatientStatus> allowedStatuses = List.of(PatientStatus.SCREENING, PatientStatus.ENROLLED, PatientStatus.ACTIVE);
        if (!allowedStatuses.contains(patient.getEnrollmentStatus())) {
            log.warn("registerSample failed: Patient enrollment status is invalid for sample creation: {}", patient.getEnrollmentStatus());
            throw new BadRequestException("Cannot register sample for patient with status: " + patient.getEnrollmentStatus());
        }

        if (patient.getProtocol() == null || !patient.getProtocol().getProtocolId().equals(protocol.getProtocolId())) {
            log.warn("registerSample failed: Patient's protocol does not match the sample's protocol.");
            throw new BadRequestException("Patient's protocol does not match the sample's protocol.");
        }

        Sample sample = Sample.builder()
                .protocol(protocol)
                .patient(patient)
                .site(patientSite)
                .collectedDate(null)
                .sampleType(dto.getSampleType())
                .status(SampleStatus.REQUESTED)
                .requestedTests(dto.getRequestedTests())
                .collectedBy(null)
                .createdAt(LocalDateTime.now())
                .build();

        Sample saved = sampleRepository.save(sample);
        log.info("registerSample: Saved sample entity for ID: {}", saved.getSampleId());
        auditLogService.log("SAMPLE_REGISTER",
                "Registered sample type=" + saved.getSampleType() + " for patient=" + patient.getName());

        sendSampleNotification(saved, "registered");

        log.info("registerSample: Successfully registered sample ID: {}", saved.getSampleId());
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public List<SampleDto> searchSamples(String sampleType, SampleStatus status) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));

        List<Sample> samples;
        if (isInvestigator) {
            samples = sampleRepository.searchAccessibleForInvestigator(sampleType, status, null, null, username);
            // used when searching for multiple records to ensure Performance & Memory Efficiency
        } else if (isLabTech) {
            String siteId = currentUserSiteId();
            samples = siteId == null ? List.of()
                    : sampleRepository.searchForLabTechSite(sampleType, status, null, null, siteId);
        } else {
            samples = sampleRepository.searchSamples(sampleType, status);
        }
        samples = filterSamplesByScope(samples);//validating research scientist access for the list of samples
        return samples.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    private String currentUserSiteId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
                .map(User::getAssignedSite)
                .map(Site::getSiteId)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public SampleDto getSampleById(String id) {
        Sample sample = sampleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sample not found: " + id));
        validateInvestigatorAccess(sample);
        validateLabTechAccess(sample); // used for single record lookups
        validateResearchScientistAccess(sample);
        return mapToDto(sample);
    }

    @Transactional(readOnly = true)
    public List<SampleDto> getSamplesByPatient(String patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));

        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));

        if (isInvestigator) {
            validateInvestigatorPatientAccess(patient);
        }

        List<Sample> samples;
        if (isLabTech) {
            String siteId = currentUserSiteId();
            if (siteId == null) {
                throw new org.springframework.security.access.AccessDeniedException("Lab Technician is not assigned to any site.");
            }
            User enroller = userRepository.findByUsername(patient.getEnrolledBy()).orElse(null);
            if (enroller == null || enroller.getAssignedSite() == null || !enroller.getAssignedSite().getSiteId().equalsIgnoreCase(siteId)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: You do not have permission to access sample data for this patient.");
            }
            samples = sampleRepository.searchForLabTechSite(null, null, null, patientId, siteId);
        } else {
            samples = sampleRepository.findByPatientPatientId(patientId);
        }

        samples = filterSamplesByScope(samples);
        return samples.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<SampleDto> getSamplesByProtocol(String protocolId) {
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + protocolId));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));

        if (isInvestigator && !com.lifesci360.security.PatientAccessPolicy
                .isInvestigatorAllocatedToProtocol(username, protocol)) {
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

        List<Sample> samples;
        if (isInvestigator) {
            samples = sampleRepository.searchAccessibleForInvestigator(null, null, protocolId, null, username);
        } else if (isLabTech) {
            String siteId = currentUserSiteId();
            if (siteId == null) {
                throw new org.springframework.security.access.AccessDeniedException("Lab Technician is not assigned to any site.");
            }
            samples = sampleRepository.searchForLabTechSite(null, null, protocolId, null, siteId);
        } else {
            samples = sampleRepository.findByProtocolProtocolId(protocolId);
        }

        samples = filterSamplesByScope(samples);
        return samples.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public SampleDto updateStatus(String id, SampleStatus newStatus) {
        log.info("updateStatus: Attempting status update for sample ID: {} to new status: {}", id, newStatus);
        Sample sample = sampleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sample not found: " + id));

        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        if (!isLabTech) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied: Only Lab Technicians can update sample status.");
        }

        //validateInvestigatorAccess(sample);
        validateLabTechAccess(sample);

        SampleStatus oldStatus = sample.getStatus();
        SampleStatus targetStatus = newStatus;

        if (oldStatus != targetStatus) {
            if (SampleStatus.REJECTED == oldStatus || SampleStatus.DISPOSED == oldStatus) {
                log.warn("updateStatus failed: Sample ID: {} is in a terminal state: {}", id, oldStatus);
                throw new BadRequestException("Sample is in a terminal state (" + oldStatus + ") and status cannot be updated.");
            }

            boolean valid = false;
            switch (oldStatus) {
                case REQUESTED:
                    valid = SampleStatus.COLLECTED == targetStatus || SampleStatus.REJECTED == targetStatus;
                    break;
                case COLLECTED:
                    valid = SampleStatus.PROCESSING == targetStatus || SampleStatus.REJECTED == targetStatus;
                    break;
                case PROCESSING:
                    valid = SampleStatus.ANALYZED == targetStatus || SampleStatus.REJECTED == targetStatus;
                    break;
                case ANALYZED:
                    valid = SampleStatus.STORED == targetStatus || SampleStatus.DISPOSED == targetStatus;
                    break;
                case STORED:
                    valid = SampleStatus.DISPOSED == targetStatus;
                    break;
            }

            if (!valid) {
                log.warn("updateStatus failed: Invalid transition from {} to {} for sample ID: {}", oldStatus, targetStatus, id);
                throw new BadRequestException("Invalid sample status transition from " + oldStatus + " to " + targetStatus);
            }
        }

        if (targetStatus == SampleStatus.COLLECTED) {
            LocalDate collectedDate = LocalDate.now();
            LocalDate createdDate = sample.getCreatedAt().toLocalDate();
            if (collectedDate.isBefore(createdDate)) {
                log.warn("updateStatus failed: Collection date cannot be before creation date.");
                throw new BadRequestException("Sample collection date cannot be before the sample creation date.");
            }
            Protocol protocol = sample.getProtocol();
            LocalDate start = protocol.getStartDate();
            LocalDate end = protocol.getEndDate();
            if (start != null && collectedDate.isBefore(start)) {
                log.warn("updateStatus failed: Collection date cannot be before protocol start date.");
                throw new BadRequestException("Sample collection date cannot be before the protocol start date.");
            }
            if (end != null && collectedDate.isAfter(end)) {
                log.warn("updateStatus failed: Collection date cannot be after protocol end date.");
                throw new BadRequestException("Sample collection date cannot be after the protocol end date.");
            }
            sample.setCollectedDate(collectedDate);
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            sample.setCollectedBy(username);
        }

        sample.setStatus(targetStatus);
        sample.setUpdatedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        sample.setUpdatedAt(LocalDateTime.now());
        Sample updated = sampleRepository.save(sample);
        log.info("updateStatus: Saved status update for sample ID: {} to: {}", id, targetStatus);
        auditLogService.log("SAMPLE_STATUS_UPDATE",
                "Sample " + id + " status updated from " + oldStatus + " to " + targetStatus);

        sendSampleNotification(updated, "status updated");

        log.info("updateStatus: Status update completed successfully for sample ID: {}", id);
        return mapToDto(updated);
    }
    private SampleDto mapToDto(Sample s) {
        return SampleDto.builder()
                .sampleId(s.getSampleId())
                .protocolId(s.getProtocol() != null ? s.getProtocol().getProtocolId() : null)

                .patientId(s.getPatient() != null ? s.getPatient().getPatientId() : null)
                .collectedDate(s.getCollectedDate())
                .sampleType(s.getSampleType())
                .status(s.getStatus())
                .requestedTests(s.getRequestedTests())
                .collectedBy(s.getCollectedBy())
                .siteId(s.getSite() != null ? s.getSite().getSiteId() : null)
                .siteName(s.getSite() != null ? s.getSite().getName() : "Deleted Site")
                .createdAt(s.getCreatedAt())
                .updatedBy(s.getUpdatedBy())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    private void sendSampleNotification(Sample sample, String action) {
        if (sample.getProtocol() == null || sample.getPatient() == null) {
            return;
        }

        // Do not generate notifications for routine sample CRUD operations or normal processing steps
        if (sample.getStatus() != SampleStatus.REJECTED && sample.getStatus() != SampleStatus.DISPOSED) {
            return;
        }

        String title = "SAMPLE ALERT: Sample " + sample.getSampleId() + " " + sample.getStatus().name();
        String message = "Sample '" + sample.getSampleId() + "' of type '" + sample.getSampleType() + "' for Patient " +
                sample.getPatient().getName() + " (" + sample.getPatient().getPatientId() + ") has been " + sample.getStatus().name();

        String category = sample.getStatus() == SampleStatus.REJECTED ? "CRITICAL" : "WARNING";

        notificationService.sendNotificationToRole(RoleName.ROLE_INVESTIGATOR, title, message, category);
        if (sample.getPatient().getEnrolledBy() != null) {
            userRepository.findByUsername(sample.getPatient().getEnrolledBy()).ifPresent(enroller -> {
                notificationService.sendNotificationToUser(enroller, title, message, category);
            });
        }

        Site sampleSite = getSampleSite(sample);
        if (sampleSite != null && sampleSite.getLabTechnicians() != null) {
            for (User lt : sampleSite.getLabTechnicians()) {
                if (lt.getRole() != null && com.lifesci360.constant.RoleName.ROLE_LAB_TECHNICIAN == lt.getRole().getName()) {
                    notificationService.sendNotificationToUser(lt, title, message, category);
                }
            }
        }
    }
}