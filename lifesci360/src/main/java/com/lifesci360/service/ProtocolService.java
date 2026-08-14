package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.ProtocolDocumentDto;
import com.lifesci360.dto.ProtocolDto;
import com.lifesci360.dto.ProtocolStepDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.exception.ProtocolValidationException;
import com.lifesci360.model.Protocol;
import com.lifesci360.model.ProtocolDocument;
import com.lifesci360.model.ProtocolStep;
import com.lifesci360.model.Site;
import com.lifesci360.model.SiteAllocation;
import com.lifesci360.model.User;
import com.lifesci360.dto.SiteDto;
import com.lifesci360.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class ProtocolService {

    private final ProtocolRepository protocolRepository;
    private final ProtocolStepRepository protocolStepRepository;
    private final ProtocolDocumentRepository protocolDocumentRepository;
    private final SiteRepository siteRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final SiteAllocationRepository siteAllocationRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;

    public ProtocolService(ProtocolRepository protocolRepository,
                           ProtocolStepRepository protocolStepRepository,
                           ProtocolDocumentRepository protocolDocumentRepository,
                           SiteRepository siteRepository,
                           NotificationService notificationService,
                           AuditLogService auditLogService,
                           SiteAllocationRepository siteAllocationRepository,
                           PatientRepository patientRepository,
                           UserRepository userRepository) {
        this.protocolRepository = protocolRepository;
        this.protocolStepRepository = protocolStepRepository;
        this.protocolDocumentRepository = protocolDocumentRepository;
        this.siteRepository = siteRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.siteAllocationRepository = siteAllocationRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProtocolDto createProtocol(ProtocolDto dto) {
        return createProtocol(dto, false);
    }

    @Transactional
    public ProtocolDto createProtocol(ProtocolDto dto, boolean ignoreDuplicateWarning) {
        log.info("createProtocol called with studyCode: {}, ignoreDuplicateWarning: {}", dto.getStudyCode(), ignoreDuplicateWarning);

        if (dto.getSteps() == null || dto.getSteps().isEmpty()) {
            java.util.Map<String, String> errors = new java.util.LinkedHashMap<>();
            errors.put("steps", "At least one protocol step is required");
            throw new ProtocolValidationException(errors);
        }

        java.util.Map<String, String> dateErrors = new java.util.LinkedHashMap<>();
        if (dto.getStartDate() == null) {
            dateErrors.put("startDate", "Protocol start date is required");
        } else if (dto.getStartDate().isBefore(java.time.LocalDate.now())) {
            dateErrors.put("startDate", "Protocol start date must be today or in the future");
        }

        if (dto.getEndDate() == null) {
            dateErrors.put("endDate", "Protocol end date is required");
        }

        if (dto.getStartDate() != null && dto.getEndDate() != null && dto.getEndDate().isBefore(dto.getStartDate())) {
            dateErrors.put("endDate", "Protocol end date must be after the Protocol start date");
        }

        if (!dateErrors.isEmpty()) {
            throw new ProtocolValidationException(dateErrors);
        }

        if (dto.getDocuments() != null && !dto.getDocuments().isEmpty()) {
            log.warn("createProtocol rejected: documents present in creation payload");
            throw new BadRequestException("Documents cannot be uploaded or linked during protocol creation. " +
                    "Please create the protocol draft first, then use the document upload API (POST /api/protocols/{id}/documents) to attach files.");
        }

        if (dto.getStudyCode() != null && !dto.getStudyCode().trim().isEmpty()) {
            if (protocolRepository.existsByStudyCode(dto.getStudyCode().trim())) {
                log.warn("createProtocol rejected: study code already in use: {}", dto.getStudyCode());
                java.util.Map<String, String> errors = new java.util.LinkedHashMap<>();
                errors.put("studyCode", "Study code is already in use: " + dto.getStudyCode());
                throw new ProtocolValidationException(errors);
            }
        }

        if (!ignoreDuplicateWarning) {
            List<Protocol> allProtocols = protocolRepository.findAll();
            for (Protocol p : allProtocols) {
                boolean titleMatch = dto.getTitle() != null && p.getTitle() != null && dto.getTitle().trim().equalsIgnoreCase(p.getTitle().trim());
                boolean phaseMatch = dto.getPhase() != null && p.getPhase() != null && dto.getPhase().trim().equalsIgnoreCase(p.getPhase().trim());

                boolean startMatch = (dto.getStartDate() == null && p.getStartDate() == null)
                        || (dto.getStartDate() != null && dto.getStartDate().equals(p.getStartDate()));

                boolean endMatch = (dto.getEndDate() == null && p.getEndDate() == null)
                        || (dto.getEndDate() != null && dto.getEndDate().equals(p.getEndDate()));

                if (titleMatch && phaseMatch && startMatch && endMatch) {
                    log.warn("createProtocol rejected: duplicate protocol detected with ID: {}", p.getProtocolId());
                    java.util.Map<String, String> errors = new java.util.LinkedHashMap<>();
                    errors.put("duplicate", "Warning: A similar protocol already exists with ID: " + p.getProtocolId()
                            + ". Use ignoreDuplicateWarning=true parameter to bypass this check.");
                    throw new ProtocolValidationException(errors);
                }
            }
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        ProtocolStatus status = ProtocolStatus.ACTIVE;
        if (dto.getStatus() != null) {
            status = dto.getStatus();
        }

        Protocol protocol = Protocol.builder()
                .title(dto.getTitle())
                .phase(dto.getPhase())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .status(status)
                .objective(dto.getObjective())
                .inclusionCriteria(dto.getInclusionCriteria())
                .exclusionCriteria(dto.getExclusionCriteria())
                .studyCode(dto.getStudyCode() != null ? dto.getStudyCode().trim() : null)
                .createdBy(username)
                .createdAt(LocalDateTime.now())
                .build();

        if (dto.getSteps() != null) {
            List<ProtocolStep> steps = dto.getSteps().stream()
                    .map(stepDto -> ProtocolStep.builder()
                            .protocol(protocol)
                            .stepNumber(stepDto.getStepNumber())
                            .visitName(stepDto.getVisitName())
                            .dayNumber(stepDto.getDayNumber())
                            .description(stepDto.getDescription())
                            .testRequired(stepDto.getTestRequired() != null ? stepDto.getTestRequired() : false)
                            .testName(stepDto.getTestName())
                            .sampleType(stepDto.getSampleType())
                            .criteria(stepDto.getCriteria())
                            .build())
                    .collect(Collectors.toList());
            protocol.setSteps(steps);
        }

        boolean isCompletedState = ProtocolStatus.ACTIVE.equals(protocol.getStatus());
        validateProtocolData(protocol, protocol.getPhase(), protocol.getStudyCode(), protocol.getSteps(), isCompletedState, true);

        Protocol savedProtocol = protocolRepository.save(protocol);
        log.info("Protocol created successfully with ID: {}", savedProtocol.getProtocolId());
        auditLogService.log("PROTOCOL_CREATE", "Created protocol draft: " + savedProtocol.getTitle() + " (ID: " + savedProtocol.getProtocolId() + ")");

        return mapToDto(savedProtocol);
    }


    @Transactional(readOnly = true)
    public List<ProtocolDto> searchProtocols(String title, String phase, ProtocolStatus status) {
        return searchProtocols(title, phase, status, null);
    }

    @Transactional(readOnly = true)
    public List<ProtocolDto> getDeletedProtocols() {
        return protocolRepository.findAllDeleted().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ProtocolDto> searchProtocols(String title, String phase, ProtocolStatus status, String studyCode) {
        log.debug("searchProtocols called with title: {}, phase: {}, status: {}, studyCode: {}", title, phase, status, studyCode);
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isInvestigator = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));

        String cleanTitle = (title == null || title.trim().isEmpty()) ? null : title.trim();
        String cleanPhase = (phase == null || phase.trim().isEmpty()) ? null : phase.trim();
        boolean isLabTech = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
        boolean isResearchScientist = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));

        ProtocolStatus cleanStatus = status;
        String cleanStudyCode = (studyCode == null || studyCode.trim().isEmpty()) ? null : studyCode.trim();

        List<Protocol> protocols;
        if (isInvestigator) {
            protocols = protocolRepository.findProtocolsByInvestigator(username);
        } else if (isLabTech) {
            User user = userRepository.findByUsername(username).orElse(null);
            String siteId = (user != null && user.getAssignedSite() != null) ? user.getAssignedSite().getSiteId() : null;
            protocols = siteId == null ? List.of() : protocolRepository.findBySitesSiteId(siteId);
        } else if (isResearchScientist) {
            protocols = protocolRepository.findAll().stream()
                    .filter(p -> p.getCreatedBy() != null && p.getCreatedBy().equalsIgnoreCase(username))
                    .collect(Collectors.toList());
        } else {
            if (cleanTitle == null && cleanPhase == null && cleanStatus == null && cleanStudyCode == null) {
                protocols = protocolRepository.findAll();
            } else {
                protocols = protocolRepository.searchProtocols(cleanTitle, cleanPhase, cleanStatus, cleanStudyCode);
            }
        }

        boolean needsInMemoryFiltering = isInvestigator || isLabTech || isResearchScientist;
        if (needsInMemoryFiltering && (cleanTitle != null || cleanPhase != null || cleanStatus != null || cleanStudyCode != null)) {
            protocols = protocols.stream()
                    .filter(p -> cleanTitle == null || (p.getTitle() != null && p.getTitle().toLowerCase().contains(cleanTitle.toLowerCase())))
                    .filter(p -> cleanPhase == null || (p.getPhase() != null && p.getPhase().equalsIgnoreCase(cleanPhase)))
                    .filter(p -> cleanStatus == null || p.getStatus() == cleanStatus)
                    .filter(p -> cleanStudyCode == null || (p.getStudyCode() != null && p.getStudyCode().toLowerCase().contains(cleanStudyCode.toLowerCase())))
                    .collect(Collectors.toList());
        }

        log.debug("searchProtocols returning {} protocols for user: {}", protocols.size(), username);
        return protocols.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProtocolDto getProtocolById(String id) {
        log.debug("getProtocolById called for ID: {}", id);
        Protocol protocol = protocolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + id));

        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isInvestigator = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
            boolean isLabTech = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));
            boolean isResearchScientist = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_RESEARCH_SCIENTIST"));

            if (isInvestigator) {
                String username = auth.getName();
                boolean hasAccess = protocol.getAllocations().stream()
                        .anyMatch(a -> a.getInvestigator() != null && a.getInvestigator().getUsername().equals(username) && a.getStatus() == SiteStatus.ACTIVE);
                if (!hasAccess) {
                    log.warn("getProtocolById denied: investigator {} not assigned to protocol {}", auth.getName(), id);
                    throw new org.springframework.security.access.AccessDeniedException("Access denied: You are not assigned to this protocol.");
                }
            } else if (isLabTech) {
                String username = auth.getName();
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
            } else if (isResearchScientist) {
                String username = auth.getName();
                if (protocol.getCreatedBy() == null || !protocol.getCreatedBy().equalsIgnoreCase(username)) {
                    throw new org.springframework.security.access.AccessDeniedException("Access denied: You did not create this protocol.");
                }
            }
        }

        log.debug("getProtocolById returning protocol: {}", id);
        return mapToDto(protocol);
    }

    @Transactional
    public ProtocolDto updateProtocol(String id, ProtocolDto dto) {
        log.info("updateProtocol called for ID: {}", id);
        Protocol protocol = protocolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + id));

        java.util.Map<String, String> dateErrors = new java.util.LinkedHashMap<>();
        if (dto.getStartDate() == null) {
            dateErrors.put("startDate", "Protocol start date is required");
        } else if (dto.getStartDate().isBefore(java.time.LocalDate.now()) && !dto.getStartDate().equals(protocol.getStartDate())) {
            dateErrors.put("startDate", "Protocol start date must be today or in the future");
        }

        if (dto.getEndDate() == null) {
            dateErrors.put("endDate", "Protocol end date is required");
        }

        if (dto.getStartDate() != null && dto.getEndDate() != null && !dto.getEndDate().isAfter(dto.getStartDate())) {
            dateErrors.put("endDate", "Protocol end date must be after the Protocol start date");
        }

        if (!dateErrors.isEmpty()) {
            throw new ProtocolValidationException(dateErrors);
        }

        validateProtocolModifier(protocol);

        boolean wasActive = ProtocolStatus.ACTIVE.equals(protocol.getStatus());
        boolean hasExistingStudyCode = protocol.getStudyCode() != null && !protocol.getStudyCode().trim().isEmpty();

        if (dto.getStudyCode() != null && !dto.getStudyCode().trim().isEmpty()
                && (protocol.getStudyCode() == null || !protocol.getStudyCode().equalsIgnoreCase(dto.getStudyCode().trim()))) {
            if (protocolRepository.existsByStudyCode(dto.getStudyCode().trim())) {
                log.warn("updateProtocol rejected: study code already in use: {}", dto.getStudyCode());
                java.util.Map<String, String> errors = new java.util.LinkedHashMap<>();
                errors.put("studyCode", "Study code is already in use: " + dto.getStudyCode());
                throw new ProtocolValidationException(errors);
            }
            protocol.setStudyCode(dto.getStudyCode().trim());
        } else if (dto.getStudyCode() == null || dto.getStudyCode().trim().isEmpty()) {
            protocol.setStudyCode(null);
        }

        protocol.setTitle(dto.getTitle());
        protocol.setPhase(dto.getPhase());
        protocol.setStartDate(dto.getStartDate());
        protocol.setEndDate(dto.getEndDate());
        // Status is kept immutable here; changes must go through the dedicated transition endpoint
        protocol.setObjective(dto.getObjective());
        protocol.setInclusionCriteria(dto.getInclusionCriteria());
        protocol.setExclusionCriteria(dto.getExclusionCriteria());

        if (dto.getSteps() != null) {
            Map<String, ProtocolStep> existingStepsMap = protocol.getSteps().stream()
                    .filter(s -> s.getStepId() != null)
                    .collect(Collectors.toMap(ProtocolStep::getStepId, s -> s));

            List<ProtocolStep> updatedSteps = new ArrayList<>();
            for (ProtocolStepDto stepDto : dto.getSteps()) {
                if (stepDto.getStepId() != null && existingStepsMap.containsKey(stepDto.getStepId())) {
                    ProtocolStep step = existingStepsMap.get(stepDto.getStepId());
                    step.setStepNumber(stepDto.getStepNumber());
                    step.setVisitName(stepDto.getVisitName());
                    step.setDayNumber(stepDto.getDayNumber());
                    step.setDescription(stepDto.getDescription());
                    step.setTestRequired(stepDto.getTestRequired() != null ? stepDto.getTestRequired() : false);
                    step.setTestName(stepDto.getTestName());
                    step.setSampleType(stepDto.getSampleType());
                    step.setCriteria(stepDto.getCriteria());
                    updatedSteps.add(step);
                } else {
                    ProtocolStep step = ProtocolStep.builder()
                            .protocol(protocol)
                            .stepNumber(stepDto.getStepNumber())
                            .visitName(stepDto.getVisitName())
                            .dayNumber(stepDto.getDayNumber())
                            .description(stepDto.getDescription())
                            .testRequired(stepDto.getTestRequired() != null ? stepDto.getTestRequired() : false)
                            .testName(stepDto.getTestName())
                            .sampleType(stepDto.getSampleType())
                            .criteria(stepDto.getCriteria())
                            .build();
                    updatedSteps.add(step);
                }
            }
            protocol.getSteps().clear();
            protocol.getSteps().addAll(updatedSteps);
        }

        validateProtocolData(protocol, protocol.getPhase(), protocol.getStudyCode(), protocol.getSteps(), wasActive, hasExistingStudyCode);

        Protocol updatedProtocol = protocolRepository.save(protocol);
        log.info("Protocol updated successfully: ID: {}", id);
        auditLogService.log("PROTOCOL_UPDATE", "Updated protocol details: " + updatedProtocol.getTitle() + " (ID: " + id + ")");

        return mapToDto(updatedProtocol);
    }

    @Transactional
    public void deleteProtocol(String id) {
        log.info("deleteProtocol called for ID: {}", id);
        Protocol protocol = protocolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + id));

        if (ProtocolStatus.ACTIVE.equals(protocol.getStatus())) {
            log.warn("deleteProtocol rejected: protocol {} is ACTIVE", id);
            throw new BadRequestException("Active protocols cannot be deleted. Please complete or suspend the protocol before deletion.");
        }

        if (patientRepository.existsByProtocolProtocolId(id)) {
            log.warn("deleteProtocol rejected: protocol {} has enrolled patients", id);
            throw new BadRequestException("Cannot delete protocol: patients are enrolled in it.");
        }

        String suffix = "_d_" + java.util.UUID.randomUUID().toString().substring(0, 8);
        String studyCode = protocol.getStudyCode();
        if (studyCode != null) {
            if (studyCode.length() + suffix.length() > 100) {
                studyCode = studyCode.substring(0, 100 - suffix.length());
            }
            protocol.setStudyCode(studyCode + suffix);
        }

        protocol.setDeleted(true);
        protocol.setDeletedAt(LocalDateTime.now());
        protocol.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        protocolRepository.save(protocol);
        log.info("Protocol deleted successfully: ID: {}", id);
        auditLogService.log("PROTOCOL_DELETE", "Deleted protocol: " + protocol.getTitle() + " (ID: " + id + ")");
    }

    @Transactional
    public ProtocolStepDto addStep(String protocolId, ProtocolStepDto stepDto) {
        log.info("addStep called for protocol ID: {}, step number: {}", protocolId, stepDto.getStepNumber());
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + protocolId));

        validateProtocolModifier(protocol);

        ProtocolStep step = ProtocolStep.builder()
                .protocol(protocol)
                .stepNumber(stepDto.getStepNumber())
                .visitName(stepDto.getVisitName())
                .dayNumber(stepDto.getDayNumber())
                .description(stepDto.getDescription())
                .testRequired(stepDto.getTestRequired() != null ? stepDto.getTestRequired() : false)
                .testName(stepDto.getTestName())
                .sampleType(stepDto.getSampleType())
                .criteria(stepDto.getCriteria())
                .build();

        List<ProtocolStep> stepsToValidate = new ArrayList<>(protocol.getSteps());
        stepsToValidate.add(step);

        boolean isCompletedState = ProtocolStatus.ACTIVE == protocol.getStatus();
        boolean hasExistingStudyCode = protocol.getStudyCode() != null && !protocol.getStudyCode().trim().isEmpty();
        validateProtocolData(protocol, protocol.getPhase(), protocol.getStudyCode(), stepsToValidate, isCompletedState, hasExistingStudyCode);

        ProtocolStep savedStep = protocolStepRepository.save(step);
        log.info("Step added successfully with ID: {} to protocol: {}", savedStep.getStepId(), protocolId);
        auditLogService.log("PROTOCOL_STEP_ADD", "Added workflow step " + step.getStepNumber() + " to protocol " + protocol.getTitle());

        return mapStepToDto(savedStep);
    }

    @Transactional
    public ProtocolStepDto updateStep(String protocolId, String stepId, ProtocolStepDto stepDto) {
        log.info("updateStep called for protocol: {}, step: {}", protocolId, stepId);
        ProtocolStep step = protocolStepRepository.findById(stepId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol step not found with ID: " + stepId));

        if (!step.getProtocol().getProtocolId().equals(protocolId)) {
            log.warn("updateStep rejected: step {} does not belong to protocol {}", stepId, protocolId);
            throw new BadRequestException("Step ID " + stepId + " does not belong to protocol ID " + protocolId);
        }

        validateProtocolModifier(step.getProtocol());

        step.setStepNumber(stepDto.getStepNumber());
        step.setVisitName(stepDto.getVisitName());
        step.setDayNumber(stepDto.getDayNumber());
        step.setDescription(stepDto.getDescription());
        step.setTestRequired(stepDto.getTestRequired() != null ? stepDto.getTestRequired() : false);
        step.setTestName(stepDto.getTestName());
        step.setSampleType(stepDto.getSampleType());
        step.setCriteria(stepDto.getCriteria());

        List<ProtocolStep> stepsToValidate = new ArrayList<>();
        for (ProtocolStep s : step.getProtocol().getSteps()) {
            if (s.getStepId().equals(stepId)) {
                stepsToValidate.add(step);
            } else {
                stepsToValidate.add(s);
            }
        }

        boolean isCompletedState = ProtocolStatus.ACTIVE == step.getProtocol().getStatus();
        boolean hasExistingStudyCode = step.getProtocol().getStudyCode() != null && !step.getProtocol().getStudyCode().trim().isEmpty();
        validateProtocolData(step.getProtocol(), step.getProtocol().getPhase(), step.getProtocol().getStudyCode(), stepsToValidate, isCompletedState, hasExistingStudyCode);

        ProtocolStep updatedStep = protocolStepRepository.save(step);
        log.info("Step updated successfully: ID: {} for protocol: {}", stepId, protocolId);
        auditLogService.log("PROTOCOL_STEP_UPDATE", "Updated workflow step " + step.getStepNumber() + " of protocol " + step.getProtocol().getTitle());

        return mapStepToDto(updatedStep);
    }

    @Transactional
    public void deleteStep(String protocolId, String stepId) {
        log.info("deleteStep called for protocol: {}, step: {}", protocolId, stepId);
        ProtocolStep step = protocolStepRepository.findById(stepId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol step not found with ID: " + stepId));

        if (!step.getProtocol().getProtocolId().equals(protocolId)) {
            log.warn("deleteStep rejected: step {} does not belong to protocol {}", stepId, protocolId);
            throw new BadRequestException("Step ID " + stepId + " does not belong to protocol ID " + protocolId);
        }

        validateProtocolModifier(step.getProtocol());

        if (ProtocolStatus.ACTIVE == step.getProtocol().getStatus()) {
            if (step.getProtocol().getSteps().size() <= 1) {
                log.warn("deleteStep rejected: cannot delete the only step of ACTIVE protocol {}", protocolId);
                throw new BadRequestException("Cannot delete the only step of an ACTIVE protocol. At least one step is required.");
            }
        }

        step.setDeleted(true);
        step.setDeletedAt(LocalDateTime.now());
        step.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        protocolStepRepository.save(step);
        log.info("Step deleted successfully: ID: {} from protocol: {}", stepId, protocolId);
        auditLogService.log("PROTOCOL_STEP_DELETE", "Deleted workflow step " + step.getStepNumber() + " of protocol " + step.getProtocol().getTitle());
    }

    @Transactional
    public ProtocolDocumentDto uploadDocument(String protocolId, String version, String fileName, String contentType, long fileSize, byte[] data) {
        log.info("uploadDocument called for protocol: {}, file: {}, version: {}", protocolId, fileName, version);
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + protocolId));

        validateProtocolModifier(protocol);

        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        ProtocolDocument document = ProtocolDocument.builder()
                .protocol(protocol)
                .version(version)
                .fileName(fileName)
                .contentType(contentType)
                .fileSize(fileSize)
                .uploadedBy(username)
                .uploadedAt(LocalDateTime.now())
                .documentData(data)
                .build();

        ProtocolDocument savedDoc = protocolDocumentRepository.save(document);
        log.info("Document saved successfully with ID: {} for protocol: {}", savedDoc.getDocumentId(), protocolId);
        auditLogService.log("PROTOCOL_DOC_UPLOAD", "Uploaded document version " + version + " for protocol: " + protocol.getTitle());

        return mapDocToDto(savedDoc);
    }

    @Transactional(readOnly = true)
    public List<ProtocolDocumentDto> getDocuments(String protocolId) {
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + protocolId));

        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isInvestigator = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
            if (isInvestigator) {
                String username = auth.getName();
                boolean hasAccess = protocol.getAllocations().stream()
                        .anyMatch(a -> a.getInvestigator() != null && a.getInvestigator().getUsername().equals(username) && a.getStatus() == SiteStatus.ACTIVE);
                if (!hasAccess) {
                    throw new org.springframework.security.access.AccessDeniedException("Access denied: You are not assigned to this protocol.");
                }
            }
        }
        return protocolDocumentRepository.findMetadataByProtocolId(protocolId);
    }

    @Transactional(readOnly = true)
    public ProtocolDocument getDocumentById(String documentId) {
        ProtocolDocument doc = protocolDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with ID: " + documentId));

        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isInvestigator = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
            if (isInvestigator) {
                String username = auth.getName();
                Protocol protocol = doc.getProtocol();
                boolean hasAccess = protocol.getAllocations().stream()
                        .anyMatch(a -> a.getInvestigator() != null && a.getInvestigator().getUsername().equals(username) && a.getStatus() == SiteStatus.ACTIVE);
                if (!hasAccess) {
                    throw new org.springframework.security.access.AccessDeniedException("Access denied: You are not assigned to this protocol.");
                }
            }
        }
        return doc;
    }

    @Transactional
    public void deleteDocument(String protocolId, String documentId) {
        log.info("deleteDocument called for protocol: {}, document: {}", protocolId, documentId);
        ProtocolDocument doc = protocolDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with ID: " + documentId));
        if (!doc.getProtocol().getProtocolId().equals(protocolId)) {
            log.warn("deleteDocument rejected: document {} does not belong to protocol {}", documentId, protocolId);
            throw new BadRequestException("Document ID " + documentId + " does not belong to protocol ID " + protocolId);
        }
        validateProtocolModifier(doc.getProtocol());

        doc.setDeleted(true);
        doc.setDeletedAt(LocalDateTime.now());
        doc.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        protocolDocumentRepository.save(doc);
        log.info("Document deleted successfully: ID: {} from protocol: {}", documentId, protocolId);
        auditLogService.log("PROTOCOL_DOC_DELETE", "Deleted document version " + doc.getVersion() + " (ID: " + documentId + ") for protocol: " + doc.getProtocol().getTitle());
    }

    @Transactional
    public ProtocolDto transitionProtocolStatus(String id, ProtocolStatus status) {
        log.info("transitionProtocolStatus called for ID: {}, target status: {}", id, status);
        Protocol protocol = protocolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + id));

        ProtocolStatus currentStatus = protocol.getStatus();
        ProtocolStatus newStatus = status;

        if (currentStatus == newStatus) {
            log.debug("transitionProtocolStatus: protocol {} is already in status {}", id, currentStatus);
            return mapToDto(protocol);
        }

        // Validate status transition matrix
        boolean validTransition = false;
        switch (currentStatus) {
            case ACTIVE -> {
                if (ProtocolStatus.COMPLETED == newStatus || ProtocolStatus.SUSPENDED == newStatus) validTransition = true;
            }
            case SUSPENDED -> {
                if (ProtocolStatus.ACTIVE == newStatus || ProtocolStatus.COMPLETED == newStatus) validTransition = true;
            }
            case COMPLETED -> {
                // Completed is terminal, no transitions allowed
            }
        }

        if (!validTransition) {
            log.warn("transitionProtocolStatus rejected: invalid transition {} -> {} for protocol {}", currentStatus, newStatus, id);
            throw new BadRequestException("Invalid status transition from " + currentStatus + " to " + newStatus);
        }

        // Validate role permission constraints
        boolean isAdminOrCtm = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_CLINICAL_TRIAL_MANAGER"));

        if (!isAdminOrCtm) {
            log.warn("transitionProtocolStatus denied: insufficient role for protocol {}", id);
            throw new BadRequestException("You do not have permission to transition protocol status. Only Clinical Trial Manager or Admin roles can do so.");
        }

        if (ProtocolStatus.ACTIVE == newStatus) {
            boolean hasExistingStudyCode = protocol.getStudyCode() != null && !protocol.getStudyCode().trim().isEmpty();
            boolean requireStudyCode = hasExistingStudyCode || ProtocolStatus.SUSPENDED != currentStatus;
            validateProtocolData(protocol, protocol.getPhase(), protocol.getStudyCode(), protocol.getSteps(), true, requireStudyCode);
        }

        protocol.setStatus(newStatus);
        Protocol updated = protocolRepository.save(protocol);

        log.info("Protocol status transitioned successfully: {} -> {} for protocol {}", currentStatus, newStatus, id);
        auditLogService.log("PROTOCOL_STATUS_CHANGE", "Transitioned protocol (ID: " + id + ") status from " + currentStatus + " to " + newStatus);

        // Send notifications
        if (ProtocolStatus.ACTIVE == newStatus || ProtocolStatus.SUSPENDED == newStatus || ProtocolStatus.COMPLETED == newStatus) {
            String category = "INFO";
            String actionVerb = "activated";
            if (ProtocolStatus.SUSPENDED == newStatus) {
                category = "CRITICAL";
                actionVerb = "suspended";
            } else if (ProtocolStatus.COMPLETED == newStatus) {
                actionVerb = "completed";
            }
            String title = "PROTOCOL STATUS CHANGE: " + updated.getProtocolId();
            String message = "Protocol " + updated.getTitle() + " (" + updated.getProtocolId() + ") has been " + actionVerb;

            // Notify CTM
            notificationService.sendNotificationToRole(RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, category);

            // Notify allocated Investigators
            for (SiteAllocation allocation : updated.getAllocations()) {
                // FIX: Restrict status routing context so alerts are only distributed to active site occupants
                if (allocation.getInvestigator() != null && allocation.getStatus() == SiteStatus.ACTIVE) {
                    notificationService.sendNotificationToUser(allocation.getInvestigator(), title, message, category);
                }
            }
        }

        if (ProtocolStatus.COMPLETED == newStatus) {
            for (SiteAllocation allocation : updated.getAllocations()) {
                allocation.setStatus(SiteStatus.COMPLETED);
                siteAllocationRepository.save(allocation);
            }
        }

        return mapToDto(updated);
    }

    private ProtocolDto mapToDto(Protocol protocol) {
        String createdByName = protocol.getCreatedBy();
        if (createdByName != null) {
            User user = userRepository.findByUsername(createdByName).orElse(null);
            if (user != null) {
                createdByName = user.getFirstName() + " " + user.getLastName();
            }
        }
        return ProtocolDto.builder()
                .protocolId(protocol.getProtocolId())
                .title(protocol.getTitle())
                .phase(protocol.getPhase())
                .startDate(protocol.getStartDate())
                .endDate(protocol.getEndDate())
                .status(protocol.getStatus())
                .objective(protocol.getObjective())
                .inclusionCriteria(protocol.getInclusionCriteria())
                .exclusionCriteria(protocol.getExclusionCriteria())
                .studyCode(protocol.getStudyCode())
                .createdBy(createdByName)
                .createdAt(protocol.getCreatedAt())
                .steps(protocol.getSteps() != null ? protocol.getSteps().stream().map(this::mapStepToDto).collect(Collectors.toList()) : null)
                .documents(protocol.getDocuments() != null ? protocol.getDocuments().stream().map(this::mapDocToDto).collect(Collectors.toList()) : null)
                // FIX: Filter mapping list matrix constraints to cleanly detach inactive historical profiles from current endpoint DTOs
//                .sites(protocol.getAllocations() != null ? protocol.getAllocations().stream()
//                        .filter(allocation -> allocation.getStatus() == SiteStatus.ACTIVE)
//                        .map(this::mapAllocationToSiteDto)
//                        .collect(Collectors.toList()) : null)

                .sites(protocol.getAllocations() != null ? protocol.getAllocations().stream()
                        .filter(allocation -> allocation.getStatus() == SiteStatus.ACTIVE || allocation.getStatus() == SiteStatus.COMPLETED)
                        .map(allocation -> mapAllocationToSiteDto(allocation, protocol))
                        .collect(Collectors.toList()) : null)
                .build();
    }

    private SiteDto mapAllocationToSiteDto(SiteAllocation allocation, Protocol protocol) {
        Site site = allocation.getSite();
        User investigator = allocation.getInvestigator();
        return SiteDto.builder()
                .allocationId(allocation.getAllocationId())
                .siteId(site != null ? site.getSiteId() : null)
                .name(site != null ? site.getName() : null)
                .location(site != null ? site.getLocation() : null)
                .status(site != null ? site.getStatus() : null)
                .investigatorId(investigator != null ? investigator.getId() : null)
                .investigatorName(investigator != null ?
                        (investigator.getFirstName() + " " + investigator.getLastName()) : "Deleted User")

                .protocolId(protocol != null ? protocol.getProtocolId() : null)
                .protocolTitle(protocol != null ? protocol.getTitle() : "Deleted Protocol")
                .build();
    }

    private ProtocolStepDto mapStepToDto(ProtocolStep step) {
        return ProtocolStepDto.builder()
                .stepId(step.getStepId())
                .stepNumber(step.getStepNumber())
                .visitName(step.getVisitName())
                .dayNumber(step.getDayNumber())
                .description(step.getDescription())
                .testRequired(step.getTestRequired())
                .testName(step.getTestName())
                .sampleType(step.getSampleType())
                .criteria(step.getCriteria())
                .build();
    }

    private ProtocolDocumentDto mapDocToDto(ProtocolDocument doc) {
        return ProtocolDocumentDto.builder()
                .documentId(doc.getDocumentId())
                .version(doc.getVersion())
                .fileName(doc.getFileName())
                .contentType(doc.getContentType())
                .fileSize(doc.getFileSize())
                .protocolId(doc.getProtocol().getProtocolId())
                .uploadedBy(doc.getUploadedBy())
                .uploadedAt(doc.getUploadedAt())
                .build();
    }

    private void validateProtocolModifier(Protocol protocol) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isAuthorizedRole = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_CLINICAL_TRIAL_MANAGER"));

        if (!isAuthorizedRole && !username.equalsIgnoreCase(protocol.getCreatedBy())) {
            throw new AccessDeniedException("You do not have permission to modify this protocol. Only the creator, Clinical Trial Manager, or Admin can modify it.");
        }
    }

    private void validateProtocolData(Protocol protocol, String phase, String studyCode, List<ProtocolStep> steps, boolean checkActiveOrRegistered, boolean requireStudyCode) {
        java.util.Map<String, String> errors = new java.util.LinkedHashMap<>();

        // Date Validation
        java.time.LocalDate today = java.time.LocalDate.now();
        if (protocol.getEndDate() != null) {
            if (protocol.getEndDate().isBefore(today)) {
                errors.put("endDate", "Protocol end date must not be in the past.");
            } else if (protocol.getStartDate() != null && protocol.getEndDate().isBefore(protocol.getStartDate())) {
                errors.put("endDate", "Protocol end date cannot be earlier than the start date.");
            }
        }

        // 1. Study Code Consistency Validation
        if (studyCode != null && !studyCode.trim().isEmpty() && phase != null && !phase.trim().isEmpty()) {
            String upperCode = studyCode.toUpperCase();
            String upperPhase = phase.toUpperCase();
            String[] tokens = upperCode.split("[^A-Z0-9]");
            for (String token : tokens) {
                if (token.equals("P1") || token.equals("PI")) {
                    if (!upperPhase.equals("PHASE_I")) {
                        errors.put("studyCode", "Study code phase indicator '" + token + "' is inconsistent with protocol phase '" + phase + "'.");
                    }
                } else if (token.equals("P2") || token.equals("PII")) {
                    if (!upperPhase.equals("PHASE_II")) {
                        errors.put("studyCode", "Study code phase indicator '" + token + "' is inconsistent with protocol phase '" + phase + "'.");
                    }
                } else if (token.equals("P3") || token.equals("PIII")) {
                    if (!upperPhase.equals("PHASE_III")) {
                        errors.put("studyCode", "Study code phase indicator '" + token + "' is inconsistent with protocol phase '" + phase + "'.");
                    }
                } else if (token.equals("P4") || token.equals("PIV")) {
                    if (!upperPhase.equals("PHASE_IV")) {
                        errors.put("studyCode", "Study code phase indicator '" + token + "' is inconsistent with protocol phase '" + phase + "'.");
                    }
                }
            }
        }

        // 2. Step Validations
        if (steps != null) {
            java.util.Set<Integer> stepNumbers = new java.util.HashSet<>();
            for (ProtocolStep step : steps) {
                // Unique step number validation
                if (!stepNumbers.add(step.getStepNumber())) {
                    errors.put("stepNumber", "Duplicate step number detected: " + step.getStepNumber() + ". Step numbers must be unique within a protocol.");
                }

                // Test Name validation
                if (Boolean.TRUE.equals(step.getTestRequired())) {
                    if (step.getTestName() == null || step.getTestName().isBlank()) {
                        errors.put("testName", "Test name is required when testRequired is true.");
                    }
                }
            }

            // Duplicate step detection: same visitName, dayNumber, description, sampleType
            for (int i = 0; i < steps.size(); i++) {
                ProtocolStep s1 = steps.get(i);
                for (int j = i + 1; j < steps.size(); j++) {
                    ProtocolStep s2 = steps.get(j);
                    boolean nameMatch = Objects.equals(s1.getVisitName(), s2.getVisitName());
                    boolean dayMatch = Objects.equals(s1.getDayNumber(), s2.getDayNumber());
                    boolean descMatch = Objects.equals(s1.getDescription(), s2.getDescription());
                    boolean sampleMatch = Objects.equals(s1.getSampleType(), s2.getSampleType());
                    if (nameMatch && dayMatch && descMatch && sampleMatch) {
                        errors.put("steps", "Duplicate step detected: same visitName, dayNumber, description, and sampleType within the protocol.");
                    }
                }
            }
        }

        // 3. ACTIVE Validation
        if (checkActiveOrRegistered) {
            if (protocol.getObjective() == null || protocol.getObjective().isBlank()) {
                errors.put("objective", "Objective is required for an ACTIVE protocol.");
            }
            if (protocol.getInclusionCriteria() == null || protocol.getInclusionCriteria().isBlank()) {
                errors.put("inclusionCriteria", "Inclusion Criteria is required for an ACTIVE protocol.");
            }
            if (protocol.getExclusionCriteria() == null || protocol.getExclusionCriteria().isBlank()) {
                errors.put("exclusionCriteria", "Exclusion Criteria is required for an ACTIVE protocol.");
            }
            if (requireStudyCode) {
                if (protocol.getStudyCode() == null || protocol.getStudyCode().isBlank()) {
                    errors.put("studyCode", "Study Code is required for an ACTIVE protocol.");
                }
            }
            if (steps == null || steps.isEmpty()) {
                errors.put("steps", "At least one protocol step is required for a REGISTERED or ACTIVE protocol.");
            }
        }

        if (!errors.isEmpty()) {
            throw new ProtocolValidationException(errors);
        }
    }

    private void validateSitePersonnel(Site site) {
        if (site == null) return;
        List<User> allUsers = userRepository.findAll();
        if (allUsers.isEmpty()) {
            return;
        }
        List<User> siteUsers = allUsers.stream()
                .filter(u -> u.getAssignedSite() != null && u.getAssignedSite().getSiteId().equalsIgnoreCase(site.getSiteId()))
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .collect(Collectors.toList());

        boolean hasInvestigator = siteUsers.stream()
                .anyMatch(u -> u.getRole() != null && u.getRole().getName() == RoleName.ROLE_INVESTIGATOR);
        boolean hasLabTech = siteUsers.stream()
                .anyMatch(u -> u.getRole() != null && u.getRole().getName() == RoleName.ROLE_LAB_TECHNICIAN);

        if (!hasInvestigator || !hasLabTech) {
            throw new BadRequestException("Cannot assign site to protocol: The site must have at least one active Investigator and one active Lab Technician.");
        }
    }

    @Transactional
    public ProtocolDto assignSite(String protocolId, String allocationId) {
        log.info("assignSite called for protocol: {}, allocation: {}", protocolId, allocationId);
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + protocolId));
        if (ProtocolStatus.ACTIVE != protocol.getStatus()) {
            log.warn("assignSite rejected: protocol {} is not ACTIVE (current status: {})", protocolId, protocol.getStatus());
            throw new BadRequestException("Cannot assign a site to a protocol that is not ACTIVE. Current status: " + protocol.getStatus());
        }
        SiteAllocation allocation = siteAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Site allocation not found with Allocation ID: " + allocationId));

        // FIX: Assert allocation baseline state checks to block structural recycling of inactive records
        if (allocation.getStatus() == SiteStatus.INACTIVE) {
            log.warn("assignSite rejected: allocation {} is INACTIVE", allocationId);
            throw new BadRequestException("Cannot assign site: The selected investigator allocation record is historical/INACTIVE.");
        }

        if (allocation.getSite() != null && SiteStatus.INACTIVE == allocation.getSite().getStatus()) {
            log.warn("assignSite rejected: site in allocation {} is INACTIVE", allocationId);
            throw new BadRequestException("Cannot assign site: The site is currently INACTIVE.");
        }

        validateSitePersonnel(allocation.getSite());

        if (protocol.getAllocations().contains(allocation)) {
            log.debug("assignSite: allocation {} already assigned to protocol {}", allocationId, protocolId);
            return mapToDto(protocol);
        }

        protocol.getAllocations().add(allocation);
        Protocol saved = protocolRepository.save(protocol);
        log.info("Site assigned successfully: allocation {} to protocol {}", allocationId, protocolId);
        auditLogService.log("PROTOCOL_SITE_ASSIGN", "Assigned site " + allocation.getSite().getName() + " (Allocation ID: " + allocationId + ") to protocol " + protocol.getTitle());

        return mapToDto(saved);
    }

    @Transactional
    public ProtocolDto unassignSite(String protocolId, String allocationId) {
        log.info("unassignSite called for protocol: {}, allocation: {}", protocolId, allocationId);
        Protocol protocol = protocolRepository.findById(protocolId)
                .orElseThrow(() -> new ResourceNotFoundException("Protocol not found with ID: " + protocolId));
        SiteAllocation allocation = siteAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Site allocation not found with Allocation ID: " + allocationId));

        if (!protocol.getAllocations().contains(allocation)) {
            log.warn("unassignSite rejected: allocation {} is not assigned to protocol {}", allocationId, protocolId);
            throw new BadRequestException("Site allocation is not assigned to this protocol.");
        }

        protocol.getAllocations().remove(allocation);
        Protocol saved = protocolRepository.save(protocol);
        log.info("Site unassigned successfully: allocation {} from protocol {}", allocationId, protocolId);
        auditLogService.log("PROTOCOL_SITE_UNASSIGN", "Removed site " + allocation.getSite().getName() + " (Allocation ID: " + allocationId + ") from protocol " + protocol.getTitle());

        return mapToDto(saved);
    }
}