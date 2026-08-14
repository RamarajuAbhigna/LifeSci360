package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.VisitDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class VisitService {

    private final VisitRepository visitRepository;
    private final PatientRepository patientRepository;
    private final ProtocolRepository protocolRepository;
    private final UserRepository userRepository;
    private final SiteRepository siteRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public VisitService(VisitRepository visitRepository,
                        PatientRepository patientRepository,
                        ProtocolRepository protocolRepository,
                        UserRepository userRepository,
                        SiteRepository siteRepository,
                        NotificationService notificationService,
                        AuditLogService auditLogService) {
        this.visitRepository = visitRepository;
        this.patientRepository = patientRepository;
        this.protocolRepository = protocolRepository;
        this.userRepository = userRepository;
        this.siteRepository = siteRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    private Site getInvestigatorHomeSite() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        if (isInvestigator) {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
            if (user.getAssignedSite() == null) {
                throw new org.springframework.security.access.AccessDeniedException("Investigator is not assigned to any site.");
            }
            return user.getAssignedSite();
        }
        return null;
    }

    private void validateVisitStatusTransition(VisitStatus oldStatus, VisitStatus newStatus) {
        if (oldStatus == newStatus) {
            return;
        }

        // Terminal states cannot be transitioned out of
        if (List.of(VisitStatus.COMPLETED, VisitStatus.MISSED, VisitStatus.CANCELLED).contains(oldStatus)) {
            throw new BadRequestException("Visit is in a terminal state (" + oldStatus + ") and cannot transition to " + newStatus);
        }
    }

    private void validateInvestigatorAccess(Protocol protocol) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));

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

    /**
     * Patient-level access for a visit: an investigator must be authorized for the visit's patient
     * (ownership or same-protocol-same-site), and a lab technician must belong to the patient's site.
     * Other roles keep their existing RBAC permissions.
     */
    private void validateInvestigatorAccess(Visit visit) {
        validatePatientAccess(visit.getPatient());
    }

    private String patientSiteId(Patient patient) {
        if (patient == null || patient.getEnrolledBy() == null) {
            return null;
        }
        return userRepository.findByUsername(patient.getEnrolledBy())
                .map(User::getAssignedSite)
                .map(Site::getSiteId)
                .orElse(null);
    }

    private void validatePatientAccess(Patient patient) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));

        if (isInvestigator
                && !com.lifesci360.security.PatientAccessPolicy.canInvestigatorAccessPatient(username, patient)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Access denied: This patient is not under your care.");
        }
        if (isLabTech) {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
            Site homeSite = user.getAssignedSite();
            if (homeSite == null) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Lab Technician is not assigned to any site.");
            }
            String patientSite = patientSiteId(patient);
            if (patientSite == null || !patientSite.equals(homeSite.getSiteId())) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Access denied: This patient does not belong to your assigned site.");
            }
        }
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));
        if (isResearchScientist) {
            if (patient.getProtocol() == null || patient.getProtocol().getCreatedBy() == null || !patient.getProtocol().getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create the protocol for this patient.");
            }
        }
    }

    private void validateScopedAccess(Visit visit) {
        if (visit == null) return;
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
            String pSite = patientSiteId(visit.getPatient());
            if (pSite == null || !pSite.equals(siteId)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: This visit does not belong to your assigned site.");
            }
        }

        if (isResearchScientist) {
            if (visit.getProtocol() == null || visit.getProtocol().getCreatedBy() == null || !visit.getProtocol().getCreatedBy().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create the protocol for this visit.");
            }
        }
    }

    private List<Visit> filterVisitsByScope(List<Visit> visits) {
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
            return visits.stream()
                    .filter(v -> {
                        String pSite = patientSiteId(v.getPatient());
                        return pSite != null && pSite.equals(siteId);
                    })
                    .collect(Collectors.toList());
        }

        if (isResearchScientist) {
            return visits.stream()
                    .filter(v -> v.getProtocol() != null && v.getProtocol().getCreatedBy() != null && v.getProtocol().getCreatedBy().equalsIgnoreCase(username))
                    .collect(Collectors.toList());
        }

        return visits;
    }
    @Transactional
    public VisitDto scheduleVisit(VisitDto dto) {
        log.info("scheduleVisit: Attempting to schedule visit: {} for patient: {}", dto.getVisitName(), dto.getPatientId());
        if (dto.getVisitDate() != null && dto.getVisitDate().isBefore(java.time.LocalDate.now())) {
            log.warn("scheduleVisit failed: Visit date {} is in the past.", dto.getVisitDate());
            throw new BadRequestException("Visit date cannot be in the past. Please select today or a future date.");
        }
        Patient patient = patientRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + dto.getPatientId()));

        PatientStatus currentStatus = patient.getEnrollmentStatus();
        if (PatientStatus.ENROLLED != currentStatus && PatientStatus.ACTIVE != currentStatus) {
            log.warn("scheduleVisit failed: Patient {} is in un-enrolled status {}.", patient.getPatientId(), currentStatus);
            throw new BadRequestException("Cannot schedule a visit for patient " + patient.getPatientId() +
                    " because their current status is '" + currentStatus + "'. Visits can only be assigned to ENROLLED or ACTIVE patients.");
        }

        Protocol protocol = patient.getProtocol();
        if (protocol == null) {
            log.warn("scheduleVisit failed: Patient {} is not enrolled in a protocol.", patient.getPatientId());
            throw new BadRequestException("Patient is not enrolled in a protocol.");
        }

        if (dto.getVisitDate() != null) {
            java.time.LocalDate start = protocol.getStartDate();
            java.time.LocalDate end = protocol.getEndDate();
            if (start != null && dto.getVisitDate().isBefore(start)) {
                log.warn("scheduleVisit failed: Visit date {} is before protocol start date {}.", dto.getVisitDate(), start);
                throw new BadRequestException("Visit date (" + dto.getVisitDate() + ") cannot be before the protocol start date (" + start + ").");
            }
            if (end != null && dto.getVisitDate().isAfter(end)) {
                log.warn("scheduleVisit failed: Visit date {} is after protocol end date {}.", dto.getVisitDate(), end);
                throw new BadRequestException("Visit date (" + dto.getVisitDate() + ") cannot be after the protocol end date (" + end + ").");
            }
        }

        validatePatientAccess(patient);

        boolean exists = visitRepository.existsByPatientPatientIdAndProtocolProtocolIdAndVisitNameIgnoreCaseAndVisitDate(
                patient.getPatientId(), protocol.getProtocolId(), dto.getVisitName(), dto.getVisitDate()
        );
        if (exists) {
            log.warn("scheduleVisit failed: Identical visit named {} on {} already exists.", dto.getVisitName(), dto.getVisitDate());
            throw new BadRequestException("An identical visit named '" + dto.getVisitName() + "' on " + dto.getVisitDate() + " is already scheduled for this patient.");
        }

        VisitStatus initialStatus = dto.getStatus() != null ? dto.getStatus() : VisitStatus.SCHEDULED;
        if (!List.of(VisitStatus.SCHEDULED, VisitStatus.RESCHEDULED).contains(initialStatus)) {
            log.warn("scheduleVisit failed: Invalid initial status: {}", initialStatus);
            throw new BadRequestException("Initial visit status must be SCHEDULED or RESCHEDULED.");
        }

        Visit visit = Visit.builder()
                .patient(patient)
                .protocol(protocol)
                .visitName(dto.getVisitName())
                .visitDate(dto.getVisitDate())
                .status(initialStatus)
                .notes(dto.getNotes())
                .build();

        Visit saved = visitRepository.save(visit);
        log.info("scheduleVisit: Successfully scheduled visit ID: {} for patient: {}", saved.getVisitId(), patient.getPatientId());
        auditLogService.log("VISIT_SCHEDULE",
                "Scheduled visit '" + saved.getVisitName() + "' for patient ID=" + saved.getPatient().getPatientId() + " on " + saved.getVisitDate());

        sendVisitNotification(saved, "scheduled");

        return mapToDto(saved);
    }
    @Transactional(readOnly = true)
    public VisitDto getVisitById(String id) {
        Visit visit = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit not found: " + id));
        validateInvestigatorAccess(visit);
        validateScopedAccess(visit);
        return mapToDto(visit);
    }

    @Transactional(readOnly = true)
    public List<VisitDto> getDeletedVisits() {
        return visitRepository.findAllDeleted().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<VisitDto> getAllVisits() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        // DB-level scoping: investigators receive only visits of patients they are authorized for.
        List<Visit> visits = isInvestigator
                ? visitRepository.findAccessibleForInvestigator(null, username)
                : visitRepository.findAll();
        visits = filterVisitsByScope(visits);
        return visits.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<VisitDto> getVisitsByPatient(String patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));

        // Investigator/Lab-tech must be authorized for this patient before any visit is returned.
        validatePatientAccess(patient);

        return visitRepository.findByPatientPatientId(patientId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<VisitDto> getVisitsByProtocol(String protocolId) {
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found: " + protocolId));
        validateInvestigatorAccess(protocol);
        return visitRepository.findByProtocolProtocolId(protocolId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<VisitDto> getVisitsByStatus(VisitStatus status) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
        List<Visit> visits = isInvestigator
                ? visitRepository.findAccessibleForInvestigator(status, username)
                : visitRepository.findByStatus(status);
        visits = filterVisitsByScope(visits);
        return visits.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public VisitDto updateVisit(String id, VisitDto dto) {
        log.info("updateVisit: Attempting to update visit ID: {}", id);
        Visit visit = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit not found: " + id));
        validateInvestigatorAccess(visit);

        java.time.LocalDate oldDate = visit.getVisitDate();
        java.time.LocalDate newDate = dto.getVisitDate();

        if (newDate != null && newDate.isBefore(java.time.LocalDate.now())) {
            log.warn("updateVisit failed: Visit date {} cannot be in the past.", newDate);
            throw new BadRequestException("Visit date cannot be in the past. Please select today or a future date.");
        }

        if (newDate != null) {
            Protocol protocol = visit.getProtocol();
            if (protocol != null) {
                java.time.LocalDate start = protocol.getStartDate();
                java.time.LocalDate end = protocol.getEndDate();
                if (start != null && newDate.isBefore(start)) {
                    log.warn("updateVisit failed: Visit date {} is before protocol start date {}.", newDate, start);
                    throw new BadRequestException("Visit date (" + newDate + ") cannot be before the protocol start date (" + start + ").");
                }
                if (end != null && newDate.isAfter(end)) {
                    log.warn("updateVisit failed: Visit date {} is after protocol end date {}.", newDate, end);
                    throw new BadRequestException("Visit date (" + newDate + ") cannot be after the protocol end date (" + end + ").");
                }
            }
        }

        boolean nameChanged = dto.getVisitName() != null && (visit.getVisitName() == null || !dto.getVisitName().equalsIgnoreCase(visit.getVisitName()));
        boolean dateChanged = newDate != null && !newDate.equals(oldDate);

        if (nameChanged || dateChanged) {
            String targetName = dto.getVisitName() != null ? dto.getVisitName() : visit.getVisitName();
            java.time.LocalDate targetDate = newDate != null ? newDate : oldDate;

            List<Visit> duplicates = visitRepository.findByPatientPatientId(visit.getPatient().getPatientId()).stream()
                    .filter(v -> v.getVisitName() != null && v.getVisitName().equalsIgnoreCase(targetName) && v.getVisitDate().equals(targetDate))
                    .collect(Collectors.toList());
            if (!duplicates.isEmpty() && !duplicates.get(0).getVisitId().equals(visit.getVisitId())) {
                log.warn("updateVisit failed: Identical visit named {} on {} already exists.", targetName, targetDate);
                throw new BadRequestException("An identical visit named '" + targetName + "' on " + targetDate + " is already scheduled for this patient.");
            }
        }

        VisitStatus oldStatus = visit.getStatus();
        VisitStatus newStatus = dto.getStatus() != null ? dto.getStatus() : oldStatus;

        if (dateChanged && (oldStatus == VisitStatus.SCHEDULED || oldStatus == VisitStatus.RESCHEDULED)) {
            newStatus = VisitStatus.RESCHEDULED;
        }

        validateVisitStatusTransition(oldStatus, newStatus);

        if (dto.getVisitName() != null) {
            visit.setVisitName(dto.getVisitName());
        }
        if (newDate != null) {
            visit.setVisitDate(newDate);
        }
        visit.setStatus(newStatus);
        if (dto.getNotes() != null) {
            visit.setNotes(dto.getNotes());
        }

        Visit updated = visitRepository.save(visit);
        log.info("updateVisit: Successfully updated visit ID: {}. Name: {}, Date: {}, Status: {}", updated.getVisitId(), updated.getVisitName(), updated.getVisitDate(), updated.getStatus());

        if (dateChanged) {
            auditLogService.log("VISIT_RESCHEDULE",
                    "Rescheduled visit ID=" + id + " from " + oldDate + " to " + newDate + ", status changed from " + oldStatus + " to " + newStatus);
        } else {
            auditLogService.log("VISIT_UPDATE",
                    "Updated visit ID=" + id + ", status changed from " + oldStatus + " to " + newStatus);
        }

        sendVisitNotification(updated, dateChanged ? "rescheduled" : "updated");

        return mapToDto(updated);
    }

    @Transactional
    public VisitDto updateVisitStatus(String id, VisitStatus status, String notes) {
        log.info("updateVisitStatus: Attempting to update status of visit ID: {} to status: {}", id, status);
        return updateVisitStatus(id, status, notes, null);
    }

    @Transactional
    public VisitDto updateVisitStatus(String id, VisitStatus status, String notes, java.time.LocalDate newDate) {
        log.info("updateVisitStatus: Attempting status/reschedule update for visit ID: {} to status: {}, newDate: {}", id, status, newDate);
        Visit visit = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit not found: " + id));
        validateInvestigatorAccess(visit);

        VisitStatus oldStatus = visit.getStatus();
        VisitStatus newStatus = status;

        validateVisitStatusTransition(oldStatus, newStatus);

        java.time.LocalDate oldDate = visit.getVisitDate();
        boolean isRescheduling = (newStatus == VisitStatus.RESCHEDULED);

        if (isRescheduling) {
            if (newDate == null) {
                log.warn("updateVisitStatus failed: New date is required for RESCHEDULED status.");
                throw new BadRequestException("New scheduled date must be provided when rescheduling a visit.");
            }
            if (newDate.isBefore(java.time.LocalDate.now())) {
                log.warn("updateVisitStatus failed: Rescheduled date {} cannot be in the past.", newDate);
                throw new BadRequestException("Visit date cannot be in the past. Please select today or a future date.");
            }

            List<Visit> duplicates = visitRepository.findByPatientPatientId(visit.getPatient().getPatientId()).stream()
                    .filter(v -> v.getVisitName() != null && v.getVisitName().equalsIgnoreCase(visit.getVisitName()) && v.getVisitDate().equals(newDate))
                    .collect(Collectors.toList());
            if (!duplicates.isEmpty() && !duplicates.get(0).getVisitId().equals(visit.getVisitId())) {
                log.warn("updateVisitStatus failed: Identical visit named {} on {} already exists.", visit.getVisitName(), newDate);
                throw new BadRequestException("An identical visit named '" + visit.getVisitName() + "' on " + newDate + " is already scheduled for this patient.");
            }

            Protocol protocol = visit.getProtocol();
            if (protocol != null) {
                java.time.LocalDate start = protocol.getStartDate();
                java.time.LocalDate end = protocol.getEndDate();
                if (start != null && newDate.isBefore(start)) {
                    log.warn("updateVisitStatus failed: Rescheduled date {} is before protocol start date {}.", newDate, start);
                    throw new BadRequestException("Visit date (" + newDate + ") cannot be before the protocol start date (" + start + ").");
                }
                if (end != null && newDate.isAfter(end)) {
                    log.warn("updateVisitStatus failed: Rescheduled date {} is after protocol end date {}.", newDate, end);
                    throw new BadRequestException("Visit date (" + newDate + ") cannot be after the protocol end date (" + end + ").");
                }
            }

            visit.setVisitDate(newDate);
        }

        if ((newStatus == VisitStatus.COMPLETED || newStatus == VisitStatus.MISSED)
                && visit.getVisitDate() != null
                && visit.getVisitDate().isAfter(java.time.LocalDate.now())) {
            log.warn("updateVisitStatus failed: Cannot mark visit ID {} as {} before its scheduled date {}.", id, newStatus, visit.getVisitDate());
            throw new BadRequestException("Visit cannot be marked as " + newStatus + " before its scheduled date (" + visit.getVisitDate() + ").");
        }

        visit.setStatus(newStatus);
        if (notes != null) {
            visit.setNotes(notes);
        }

        Visit updated = visitRepository.save(visit);
        log.info("updateVisitStatus: Successfully updated status of visit ID: {} to status: {}", updated.getVisitId(), updated.getStatus());

        if (isRescheduling) {
            auditLogService.log("VISIT_RESCHEDULE",
                    "Rescheduled visit ID=" + id + " from " + oldDate + " to " + newDate + ", status changed from " + oldStatus + " to " + newStatus);
        } else {
            auditLogService.log("VISIT_STATUS_UPDATE",
                    "Updated visit ID=" + id + " status from " + oldStatus + " to " + newStatus);
        }

        sendVisitNotification(updated, isRescheduling ? "rescheduled" : "status updated");

        return mapToDto(updated);
    }

    @Transactional
    public void deleteVisit(String id) {
        log.info("deleteVisit: Attempting to delete visit ID: {}", id);
        Visit visit = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit not found: " + id));
        validateInvestigatorAccess(visit);
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin && visit.getStatus() == VisitStatus.SCHEDULED) {
            log.warn("deleteVisit failed: Admin cannot delete scheduled visit ID: {}", id);
            throw new BadRequestException("Scheduled visits cannot be deleted by Admin.");
        }
        visit.setDeleted(true);
        visit.setDeletedAt(java.time.LocalDateTime.now());
        visit.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        visitRepository.save(visit);
        log.info("deleteVisit: Successfully deleted visit ID: {}", id);
        auditLogService.log("VISIT_DELETE", "Deleted visit ID=" + id);
    }

    private VisitDto mapToDto(Visit v) {
        return VisitDto.builder()
                .visitId(v.getVisitId())

                .patientId(v.getPatient() != null ? v.getPatient().getPatientId() : null)
                .protocolId(v.getProtocol() != null ? v.getProtocol().getProtocolId() : null)
                .visitName(v.getVisitName())
                .visitDate(v.getVisitDate())
                .status(v.getStatus())
                .notes(v.getNotes())
                .build();
    }

    private void sendVisitNotification(Visit visit, String actionType) {
        if (visit.getProtocol() == null || visit.getPatient() == null) {
            return;
        }
        String patientName = visit.getPatient().getName();
        String patientId = visit.getPatient().getPatientId();
        String visitName = visit.getVisitName();
        VisitStatus status = visit.getStatus();

        // Do not generate notifications for routine visit scheduling or rescheduling
        if (VisitStatus.MISSED != status) {
            return;
        }

        String title = "MISSED VISIT ALERT: " + visit.getVisitId() + " - " + patientName;
        String message = "Missed visit notification: Visit '" + visitName + "' for patient " + patientName + " (" + patientId + ") was MISSED on " + visit.getVisitDate();
        String category = "CRITICAL";

        notificationService.sendNotificationToRole(com.lifesci360.constant.RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, category);
        notificationService.sendNotificationToRole(com.lifesci360.constant.RoleName.ROLE_INVESTIGATOR, title, message, category);

        if (visit.getPatient().getEnrolledBy() != null) {
            userRepository.findByUsername(visit.getPatient().getEnrolledBy()).ifPresent(enroller -> {
                notificationService.sendNotificationToUser(enroller, title, message, category);
            });
        }
    }
}