package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.PatientDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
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
public class PatientService {
    private final PatientRepository patientRepository;
    private final ProtocolRepository protocolRepository;
    private final ProtocolStepRepository protocolStepRepository;

    private final UserRepository userRepository;
    private final SiteRepository siteRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public PatientService(PatientRepository patientRepository,
                          ProtocolRepository protocolRepository,
                          ProtocolStepRepository protocolStepRepository,
                          UserRepository userRepository,
                          SiteRepository siteRepository,
                          NotificationService notificationService,
                          AuditLogService auditLogService) {
        this.patientRepository = patientRepository;
        this.protocolRepository = protocolRepository;
        this.protocolStepRepository = protocolStepRepository;

        this.userRepository = userRepository;
        this.siteRepository = siteRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    private Site getCurrentUserSite() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator) {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
            Site site = user.getAssignedSite();
            if (site == null) {
                throw new org.springframework.security.access.AccessDeniedException("Investigator is not assigned to any site.");
            }
            return site;
        }
        return null;
    }

    private void validateInvestigatorAccess(Protocol protocol) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator) {
            if (protocol == null) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: Protocol is required.");
            }
            boolean hasAccess = protocol.getAllocations().stream()
                    .anyMatch(a -> a.getInvestigator() != null && a.getInvestigator().getUsername().equals(username));
            if (!hasAccess) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You are not the assigned investigator for this protocol.");
            }
        }
    }

    /**
     * Enforces investigator patient-level access: an investigator may access a patient only if they
     * enrolled the patient, or if they share the same protocol AND same site allocation as the
     * enrolling investigator. Other roles keep their existing RBAC permissions.
     */
    private void validateInvestigatorAccess(Patient patient) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator
                && !com.lifesci360.security.PatientAccessPolicy.canInvestigatorAccessPatient(username, patient)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Access denied: This patient is not under your care.");
        }
    }

    private void validateScopedAccess(Patient patient) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));

        if (isLabTech) {
            User user = userRepository.findByUsername(username).orElse(null);
            String siteId = (user != null && user.getAssignedSite() != null) ? user.getAssignedSite().getSiteId() : null;
            if (siteId == null) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: Lab Technician is not assigned to any site.");
            }
            User enroller = userRepository.findByUsername(patient.getEnrolledBy()).orElse(null);
            if (enroller == null || enroller.getAssignedSite() == null || !enroller.getAssignedSite().getSiteId().equalsIgnoreCase(siteId)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: This patient does not belong to your assigned site.");
            }
        }

        if (isResearchScientist) {
            if (patient.getProtocol() == null || patient.getProtocol().getCreatedBy() == null || !patient.getProtocol().getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You are not authorized to view patients for this protocol.");
            }
        }
    }

    private void validateScopedAccess(Protocol protocol) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));

        if (isLabTech) {
            User user = userRepository.findByUsername(username).orElse(null);
            String siteId = (user != null && user.getAssignedSite() != null) ? user.getAssignedSite().getSiteId() : null;
            if (siteId == null) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: Lab Technician is not assigned to any site.");
            }
            boolean hasAccess = protocol.getAllocations().stream()
                    .anyMatch(a -> a.getSite() != null && a.getSite().getSiteId().equalsIgnoreCase(siteId));
            if (!hasAccess) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: Protocol is not allocated to your site.");
            }
        }

        if (isResearchScientist) {
            if (protocol == null || protocol.getCreatedBy() == null || !protocol.getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create this protocol.");
            }
        }
    }

    private List<Patient> filterPatientsByScope(List<Patient> patients) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));

        if (isLabTech) {
            User user = userRepository.findByUsername(username).orElse(null);
            String siteId = (user != null && user.getAssignedSite() != null) ? user.getAssignedSite().getSiteId() : null;
            if (siteId == null) {
                return List.of();
            }
            return patients.stream()
                    .filter(p -> {
                        User enroller = userRepository.findByUsername(p.getEnrolledBy()).orElse(null);
                        return enroller != null && enroller.getAssignedSite() != null && enroller.getAssignedSite().getSiteId().equalsIgnoreCase(siteId);
                    })
                    .collect(Collectors.toList());
        }

        if (isResearchScientist) {
            return patients.stream()
                    .filter(p -> p.getProtocol() != null && p.getProtocol().getCreatedBy() != null && p.getProtocol().getCreatedBy().equalsIgnoreCase(username))
                    .collect(Collectors.toList());
        }

        return patients;
    }

    private void validateNoActiveEnrollment(String name, LocalDate dateOfBirth, String phoneNumber, String excludePatientId) {
        List<PatientStatus> activeStatuses = List.of(PatientStatus.SCREENING, PatientStatus.ENROLLED, PatientStatus.ACTIVE);

        // Phone numbers are not required to be unique across patients (e.g. a shared
        // household/guardian number), so only name + date of birth is used to detect
        // the same person already having an active enrollment.
        if (name != null && !name.trim().isEmpty() && dateOfBirth != null) {
            List<Patient> byNameAndDob = patientRepository.findByNameAndDateOfBirth(name, dateOfBirth);
            for (Patient p : byNameAndDob) {
                if (excludePatientId != null && p.getPatientId().equals(excludePatientId)) {
                    continue;
                }
                if (activeStatuses.contains(p.getEnrollmentStatus())) {
                    throw new BadRequestException("Patient with the same name and date of birth is already enrolled in a protocol under an active status: " + p.getEnrollmentStatus());
                }
            }
        }
    }    @Transactional
    public PatientDto registerPatient(PatientDto dto) {
        log.info("registerPatient: Registering new patient with name: {} and protocol ID: {}", dto.getName(), dto.getProtocolId());
        com.lifesci360.validation.PhoneValidator.validatePhoneNumber(dto.getPhoneNumber());
        if (dto.getDateOfBirth() != null && !dto.getDateOfBirth().isBefore(LocalDate.now())) {
            log.warn("registerPatient failed: Date of birth is today or in the future: {}", dto.getDateOfBirth());
            throw new BadRequestException("Date of birth cannot be today or in the future.");
        }

        if (dto.getProtocolId() == null || dto.getProtocolId().trim().isEmpty()) {
            log.warn("registerPatient failed: Protocol ID is missing.");
            throw new BadRequestException("Protocol ID is required for patient registration.");
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PatientStatus initialStatus = dto.getEnrollmentStatus() != null ? dto.getEnrollmentStatus() : PatientStatus.SCREENING;

        List<PatientStatus> activeStatuses = List.of(PatientStatus.SCREENING, PatientStatus.ENROLLED, PatientStatus.ACTIVE);
        if (activeStatuses.contains(initialStatus)) {
            validateNoActiveEnrollment(dto.getName(), dto.getDateOfBirth(), dto.getPhoneNumber(), null);
        }

        Protocol protocol = protocolRepository.findById(dto.getProtocolId())
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + dto.getProtocolId()));
        validateInvestigatorAccess(protocol);

        if (ProtocolStatus.COMPLETED.equals(protocol.getStatus())) {
            log.warn("registerPatient failed: Protocol {} is COMPLETED.", protocol.getProtocolId());
            throw new BadRequestException("No new patient enrollment or assignment is allowed for a COMPLETED protocol.");
        }

        LocalDate enrolledDate = null;
        if (PatientStatus.ACTIVE.equals(initialStatus) || PatientStatus.ENROLLED.equals(initialStatus)) {
            enrolledDate = dto.getEnrolledDate() != null ? dto.getEnrolledDate() : LocalDate.now();
        } else if (dto.getEnrolledDate() != null) {
            enrolledDate = dto.getEnrolledDate();
        }

        if (enrolledDate != null && enrolledDate.isAfter(LocalDate.now())) {
            log.warn("registerPatient failed: Enrollment date is in the future: {}", enrolledDate);
            throw new BadRequestException("Enrollment date cannot be in the future.");
        }

        Patient patient = Patient.builder()
                .name(dto.getName())
                .dateOfBirth(dto.getDateOfBirth())
                .gender(dto.getGender())
                .contactInfo(dto.getContactInfo())
                .phoneNumber(dto.getPhoneNumber())
                .enrollmentStatus(initialStatus)
                .protocol(protocol)
                .enrolledBy(username)
                .enrolledDate(enrolledDate)
                .createdAt(LocalDateTime.now())
                .build();

        Patient saved = patientRepository.save(patient);
        log.info("registerPatient: Saved patient entity for patient ID: {} under protocol: {}", saved.getPatientId(), protocol.getProtocolId());
        auditLogService.log("PATIENT_REGISTER", "Registered patient " + saved.getName() + " with status " + saved.getEnrollmentStatus());

        // Trigger notification
        sendPatientNotification(saved, "registered");

        log.info("registerPatient: Patient registration completed successfully for patient ID: {}", saved.getPatientId());
        return mapToDto(saved);
    }
    @Transactional(readOnly = true)
    public PatientDto getPatientById(String id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));
        validateInvestigatorAccess(patient);
        validateScopedAccess(patient);
        return mapToDto(patient);
    }

    @Transactional(readOnly = true)
    public List<PatientDto> getAllPatients() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        // DB-level scoping: investigators get only their accessible patients straight from the query.
        List<Patient> patients = isInvestigator
                ? patientRepository.searchAccessibleForInvestigator(null, null, null, username)
                : patientRepository.findAll();
        patients = filterPatientsByScope(patients);
        return patients.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }



    @Transactional(readOnly = true)
    public List<PatientDto> searchPatients(String name, PatientStatus enrollmentStatus) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        // DB-level scoping: the ownership/shared-site filter is applied inside the query for investigators.
        List<Patient> patients = isInvestigator
                ? patientRepository.searchAccessibleForInvestigator(name, enrollmentStatus, null, username)
                : patientRepository.searchPatients(name, enrollmentStatus);
        patients = filterPatientsByScope(patients);
        return patients.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PatientDto> getPatientsByProtocol(String protocolId) {
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + protocolId));
        validateInvestigatorAccess(protocol);
        validateScopedAccess(protocol);
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        // DB-level scoping: investigators receive only their accessible patients within the protocol.
        List<Patient> patients = isInvestigator
                ? patientRepository.searchAccessibleForInvestigator(null, null, protocolId, username)
                : patientRepository.findByProtocolProtocolId(protocolId);
        patients = filterPatientsByScope(patients);
        return patients.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }
    @Transactional
    public PatientDto updatePatient(String id, PatientDto dto) {
        log.info("updatePatient: Updating patient ID: {} with request details.", id);
        com.lifesci360.validation.PhoneValidator.validatePhoneNumber(dto.getPhoneNumber());
        if (dto.getDateOfBirth() != null && !dto.getDateOfBirth().isBefore(LocalDate.now())) {
            log.warn("updatePatient failed: Date of birth is today or in the future: {}", dto.getDateOfBirth());
            throw new BadRequestException("Date of birth cannot be today or in the future.");
        }

        if (dto.getEnrolledDate() != null && dto.getEnrolledDate().isAfter(LocalDate.now())) {
            log.warn("updatePatient failed: Enrollment date is in the future: {}", dto.getEnrolledDate());
            throw new BadRequestException("Enrollment date cannot be in the future.");
        }

        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));
        validateInvestigatorAccess(patient);

        if (dto.getProtocolId() == null || dto.getProtocolId().trim().isEmpty()) {
            log.warn("updatePatient failed: Protocol ID is missing.");
            throw new BadRequestException("Protocol ID is required and cannot be empty.");
        }

        // Fixes the state modification tracking bug 100% cleanly
        PatientStatus oldStatus = patient.getEnrollmentStatus();
        PatientStatus newStatus = dto.getEnrollmentStatus() != null ? dto.getEnrollmentStatus() : oldStatus;
        validateStatusTransition(oldStatus, newStatus);

        List<PatientStatus> activeStatuses = List.of(PatientStatus.SCREENING, PatientStatus.ENROLLED, PatientStatus.ACTIVE);
        if (activeStatuses.contains(newStatus)) {
            validateNoActiveEnrollment(dto.getName(), dto.getDateOfBirth(), dto.getPhoneNumber(), id);
        }

        Protocol protocol = patient.getProtocol();
        if (protocol == null || !protocol.getProtocolId().equals(dto.getProtocolId())) {
            protocol = protocolRepository.findById(dto.getProtocolId())
                    .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + dto.getProtocolId()));
            validateInvestigatorAccess(protocol);
            if (ProtocolStatus.COMPLETED.equals(protocol.getStatus())) {
                log.warn("updatePatient failed: Protocol {} is COMPLETED.", protocol.getProtocolId());
                throw new BadRequestException("No new patient enrollment or assignment is allowed for a COMPLETED protocol.");
            }
            patient.setProtocol(protocol);
        }

        patient.setName(dto.getName());
        patient.setDateOfBirth(dto.getDateOfBirth());
        patient.setGender(dto.getGender());
        patient.setContactInfo(dto.getContactInfo());
        patient.setPhoneNumber(dto.getPhoneNumber());
        patient.setEnrollmentStatus(newStatus);

        if (PatientStatus.ACTIVE.equals(newStatus) || PatientStatus.ENROLLED.equals(newStatus)) {
            if (patient.getEnrolledDate() == null) {
                patient.setEnrolledDate(dto.getEnrolledDate() != null ? dto.getEnrolledDate() : LocalDate.now());
            }
        } else {
            patient.setEnrolledDate(dto.getEnrolledDate());
        }

        Patient updated = patientRepository.save(patient);
        log.info("updatePatient: Saved patient entity for ID: {} with status: {}", updated.getPatientId(), updated.getEnrollmentStatus());
        auditLogService.log("PATIENT_UPDATE", "Updated patient ID=" + id + ", status changed from " + oldStatus + " to " + newStatus);

        if (oldStatus != newStatus) {
            sendPatientNotification(updated, "updated to status " + newStatus);
        }



        log.info("updatePatient: Patient profile successfully updated for ID: {}", id);
        return mapToDto(updated);
    }

    @Transactional
    public PatientDto updateEnrollmentStatus(String id, PatientStatus status) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));
        validateInvestigatorAccess(patient);

        PatientStatus oldStatus = patient.getEnrollmentStatus();
        PatientStatus newStatus = status;
        validateStatusTransition(oldStatus, newStatus);

        log.info("updateEnrollmentStatus: Updating status of patient ID: {} from {} to {}", id, oldStatus, newStatus);
        if (oldStatus == newStatus) {
            return mapToDto(patient);
        }

        List<PatientStatus> activeStatuses = List.of(PatientStatus.SCREENING, PatientStatus.ENROLLED, PatientStatus.ACTIVE);
        if (activeStatuses.contains(newStatus)) {
            validateNoActiveEnrollment(patient.getName(), patient.getDateOfBirth(), patient.getPhoneNumber(), id);
        }

        patient.setEnrollmentStatus(newStatus);
        if ((PatientStatus.ACTIVE.equals(newStatus) || PatientStatus.ENROLLED.equals(newStatus)) && patient.getEnrolledDate() == null) {
            patient.setEnrolledDate(LocalDate.now());
        }

        Patient updated = patientRepository.save(patient);
        log.info("updateEnrollmentStatus: Saved patient entity for ID: {} with new status: {}", updated.getPatientId(), updated.getEnrollmentStatus());
        auditLogService.log("PATIENT_STATUS_UPDATE", "Updated patient ID=" + id + " enrollment status to " + newStatus);

        sendPatientNotification(updated, "updated to status " + newStatus);



        log.info("updateEnrollmentStatus: Enrollment status successfully updated for patient ID: {} to {}", id, newStatus);
        return mapToDto(updated);
    }




    @Transactional(readOnly = true)
    public List<PatientDto> getPatientsByInvestigator(String investigatorId) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isCtm = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLINICAL_TRIAL_MANAGER"));
        boolean isDataManager = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DATA_MANAGER"));
        boolean isScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));

        User investigator = userRepository.findById(investigatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigator not found with ID: " + investigatorId));

        if (!isAdmin && !isCtm && !isDataManager && !isScientist) {
            if (isInvestigator) {
                // Must be the investigator themselves
                if (!investigator.getUsername().equals(username)) {
                    throw new org.springframework.security.access.AccessDeniedException("Access denied: You can only view your own patients.");
                }
            } else {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You do not have permission to view investigator patients.");
            }
        }

        // DB-level scoping: patients whose protocol is allocated to this investigator (patient -> protocol -> allocations -> investigator).
        List<Patient> patients = patientRepository.findManagedByInvestigatorId(investigatorId);

        // Apply the same ownership / same-protocol-same-site rule used by every other patient access path,
        // so this endpoint can't surface patients the investigator wouldn't otherwise be allowed to see.
        patients = patients.stream()
                .filter(p -> com.lifesci360.security.PatientAccessPolicy.canInvestigatorAccessPatient(investigator.getUsername(), p))
                .collect(Collectors.toList());

        return patients.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private PatientDto mapToDto(Patient p) {
        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean hasAccess = false;
        if (auth == null) {
            hasAccess = true;
        } else {
            hasAccess = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR")
                            || a.getAuthority().equals("ROLE_CLINICAL_TRIAL_MANAGER")
                            || a.getAuthority().equals("ROLE_DATA_MANAGER"));
        }

        String name = hasAccess ? p.getName() : "MASKED";
        LocalDate dob = hasAccess ? p.getDateOfBirth() : null;
        String phone = hasAccess ? p.getPhoneNumber() : "XXX-XXX-XXXX";
        String contactInfo = hasAccess ? p.getContactInfo() : "MASKED";

        return PatientDto.builder()
                .patientId(p.getPatientId())
                .name(name)
                .dateOfBirth(dob)
                .gender(p.getGender())
                .contactInfo(contactInfo)
                .phoneNumber(phone)
                .enrollmentStatus(p.getEnrollmentStatus())
                .protocolId(p.getProtocol() != null ? p.getProtocol().getProtocolId() : null)
                .protocolTitle(p.getProtocol() != null ? p.getProtocol().getTitle() : null)
                .enrolledBy(p.getEnrolledBy())
                .enrolledDate(p.getEnrolledDate())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private void sendPatientNotification(Patient patient, String action) {
        if (patient.getProtocol() == null) {
            return;
        }
        String upperAction = action.toUpperCase();
        // Do not generate notifications for routine registrations or normal status updates
        if (!upperAction.contains("WITHDRAWN") && !upperAction.contains("SCREEN_FAILED")) {
            return;
        }

        String title = "PATIENT EVENT: Patient " + patient.getPatientId() + " - " + action.toUpperCase();
        String message = "Patient " + patient.getName() + " (" + patient.getPatientId() + ") has been " + action +
                " under Protocol " + patient.getProtocol().getProtocolId() + " (" + patient.getProtocol().getTitle() + ")";
        String category = "WARNING";

        notificationService.sendNotificationToRole(com.lifesci360.constant.RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, category);
        notificationService.sendNotificationToRole(com.lifesci360.constant.RoleName.ROLE_INVESTIGATOR, title, message, category);

        if (patient.getEnrolledBy() != null) {
            userRepository.findByUsername(patient.getEnrolledBy()).ifPresent(enroller -> {
                notificationService.sendNotificationToUser(enroller, title, message, category);
            });
        }
    }

    private void validateStatusTransition(PatientStatus currentStatus, PatientStatus newStatus) {
        if (currentStatus == newStatus) {
            return;
        }

        // Terminal states cannot transition to anything
        if (currentStatus == PatientStatus.SCREEN_FAILED || 
            currentStatus == PatientStatus.COMPLETED || 
            currentStatus == PatientStatus.WITHDRAWN) {
            throw new BadRequestException("Invalid transition: Cannot transition from terminal status " + currentStatus);
        }

        boolean valid = false;
        switch (currentStatus) {
            case SCREENING:
                valid = (newStatus == PatientStatus.ENROLLED || newStatus == PatientStatus.SCREEN_FAILED);
                break;
            case ENROLLED:
                valid = (newStatus == PatientStatus.ACTIVE);
                break;
            case ACTIVE:
                valid = (newStatus == PatientStatus.COMPLETED || newStatus == PatientStatus.WITHDRAWN);
                break;
            default:
                break;
        }

        if (!valid) {
            throw new BadRequestException("Invalid status transition from " + currentStatus + " to " + newStatus);
        }
    }
}