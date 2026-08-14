package com.lifesci360.service;

import com.lifesci360.dto.SiteDto;
import com.lifesci360.dto.SiteAllocationDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.constant.*;
import com.lifesci360.constant.RoleName;
import com.lifesci360.repository.ProtocolRepository;
import com.lifesci360.repository.SiteRepository;
import com.lifesci360.repository.UserRepository;
import com.lifesci360.repository.LifesciSequenceCounterRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

import com.lifesci360.repository.SiteAllocationRepository;

@Service
@Slf4j
public class SiteService {

    private final SiteRepository siteRepository;
    private final ProtocolRepository protocolRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final LifesciSequenceCounterRepository lifesciSequenceCounterRepository;
    private final SiteAllocationRepository siteAllocationRepository;
    private final NotificationService notificationService;

    public SiteService(SiteRepository siteRepository,
            ProtocolRepository protocolRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            LifesciSequenceCounterRepository lifesciSequenceCounterRepository,
            SiteAllocationRepository siteAllocationRepository,
            NotificationService notificationService) {
        this.siteRepository = siteRepository;
        this.protocolRepository = protocolRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.lifesciSequenceCounterRepository = lifesciSequenceCounterRepository;
        this.siteAllocationRepository = siteAllocationRepository;
        this.notificationService = notificationService;
    }

    private void validateSitePersonnel(String siteId) {
        List<User> allUsers = userRepository.findAll();
        if (allUsers.isEmpty()) {
            return;
        }
        List<User> siteUsers = allUsers.stream()
                .filter(u -> u.getAssignedSite() != null && u.getAssignedSite().getSiteId().equalsIgnoreCase(siteId))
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
    public SiteDto createSite(SiteDto dto) {
        log.info("createSite called with name: {}, location: {}", dto.getName(), dto.getLocation());
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new BadRequestException("Site name is required.");
        }
        if (dto.getLocation() == null || dto.getLocation().isBlank()) {
            throw new BadRequestException("Site location is required.");
        }
        if (dto.getStatus() == null) {
            throw new BadRequestException("Site status is required.");
        }

        Site site = siteRepository.findByNameAndLocation(dto.getName(), dto.getLocation())
                .orElseGet(() -> Site.builder()
                        .name(dto.getName())
                        .location(dto.getLocation())
                        .status(dto.getStatus() != null ? dto.getStatus() : SiteStatus.ACTIVE)
                        .build());

        if (dto.getStatus() != null) {
            site.setStatus(dto.getStatus());
        }

        Site savedSite = siteRepository.save(site);

        if (dto.getInvestigatorId() != null && !dto.getInvestigatorId().isBlank()) {
            User investigator = userRepository.findById(dto.getInvestigatorId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Investigator not found with ID: " + dto.getInvestigatorId()));
            investigator.setAssignedSite(savedSite);
            userRepository.save(investigator);

            Optional<SiteAllocation> existingAllocation = siteAllocationRepository.findBySiteAndInvestigator(savedSite,
                    investigator);
            if (existingAllocation.isEmpty()) {
                SiteAllocation allocation = SiteAllocation.builder()
                        .site(savedSite)
                        .investigator(investigator)
                        .status(SiteStatus.ACTIVE)
                        .build();
                siteAllocationRepository.save(allocation);
            }
        }

        if (dto.getProtocolId() != null && !dto.getProtocolId().isBlank()) {
            validateSitePersonnel(savedSite.getSiteId());
            Protocol protocol = protocolRepository.findById(dto.getProtocolId())
                    .orElseThrow(
                            () -> new ResourceNotFoundException("Protocol not found with ID: " + dto.getProtocolId()));
            List<SiteAllocation> allocations = siteAllocationRepository.findBySite(savedSite);
            for (SiteAllocation allocation : allocations) {
                if (!protocol.getAllocations().contains(allocation)) {
                    protocol.getAllocations().add(allocation);
                }
            }
            protocolRepository.save(protocol);
        }

        log.info("Site created successfully with ID: {}", savedSite.getSiteId());
        auditLogService.log("SITE_CREATE",
                "Created clinical site: " + savedSite.getName() + " (ID: " + savedSite.getSiteId() + ")");
        return mapToDto(savedSite);
    }

    @Transactional
    public SiteDto updateSite(String siteId, SiteDto dto) {
        log.info("updateSite called for siteId: {}", siteId);
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new BadRequestException("Site name is required.");
        }
        if (dto.getLocation() == null || dto.getLocation().isBlank()) {
            throw new BadRequestException("Site location is required.");
        }
        if (dto.getStatus() == null) {
            throw new BadRequestException("Site status is required.");
        }

        Site site = siteRepository.findById(siteId)
                .orElseThrow(() -> new ResourceNotFoundException("Site not found with ID: " + siteId));

        boolean isCtm = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLINICAL_TRIAL_MANAGER"));
        if (isCtm) {
            if (dto.getName() != null && !site.getName().equals(dto.getName())) {
                throw new BadRequestException("Clinical Trial Managers are not allowed to modify the site name.");
            }
            if (dto.getLocation() != null && !site.getLocation().equals(dto.getLocation())) {
                throw new BadRequestException("Clinical Trial Managers are not allowed to modify the site location/address.");
            }
            if (dto.getInvestigatorId() != null && !dto.getInvestigatorId().isBlank()) {
                List<SiteAllocation> activeAllocations = siteAllocationRepository.findBySite(site).stream()
                        .filter(allocation -> allocation.getStatus() == SiteStatus.ACTIVE)
                        .collect(Collectors.toList());
                String currentInvestigatorId = activeAllocations.isEmpty() ? "" : activeAllocations.get(0).getInvestigator().getId();
                if (!currentInvestigatorId.equals(dto.getInvestigatorId())) {
                    throw new BadRequestException("Clinical Trial Managers are not allowed to modify site investigator assignment.");
                }
            }
            if (dto.getProtocolId() != null && !dto.getProtocolId().isBlank()) {
                List<Protocol> protocols = protocolRepository.findBySitesSiteId(site.getSiteId());
                boolean hasProto = protocols.stream().anyMatch(pr -> pr.getProtocolId().equals(dto.getProtocolId()));
                if (!hasProto) {
                    throw new BadRequestException("Clinical Trial Managers are not allowed to modify site protocol assignment.");
                }
            }
        }

        site.setName(dto.getName());
        site.setLocation(dto.getLocation());
        if (dto.getStatus() != null) {
            site.setStatus(dto.getStatus());
        }

        Site updatedSite = siteRepository.save(site);

        if (dto.getInvestigatorId() != null && !dto.getInvestigatorId().isBlank()) {
            User investigator = userRepository.findById(dto.getInvestigatorId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Investigator not found with ID: " + dto.getInvestigatorId()));
            investigator.setAssignedSite(updatedSite);
            userRepository.save(investigator);

            Optional<SiteAllocation> existingAllocation = siteAllocationRepository
                    .findBySiteAndInvestigator(updatedSite, investigator);
            if (existingAllocation.isEmpty()) {
                SiteAllocation allocation = SiteAllocation.builder()
                        .site(updatedSite)
                        .investigator(investigator)
                        .status(SiteStatus.ACTIVE)
                        .build();
                siteAllocationRepository.save(allocation);
            }
        }

        if (dto.getProtocolId() != null && !dto.getProtocolId().isBlank()) {
            validateSitePersonnel(updatedSite.getSiteId());
            Protocol protocol = protocolRepository.findById(dto.getProtocolId())
                    .orElseThrow(
                            () -> new ResourceNotFoundException("Protocol not found with ID: " + dto.getProtocolId()));
            List<SiteAllocation> allocations = siteAllocationRepository.findBySite(updatedSite);
            for (SiteAllocation allocation : allocations) {
                if (!protocol.getAllocations().contains(allocation)) {
                    protocol.getAllocations().add(allocation);
                }
            }
            protocolRepository.save(protocol);
        }

        log.info("Site updated successfully: ID: {}", siteId);
        auditLogService.log("SITE_UPDATE", "Updated clinical site: " + updatedSite.getName() + " (ID: " + siteId + ")");
        return mapToDto(updatedSite);
    }

    @Transactional(readOnly = true)
    public List<SiteDto> getAllSites() {
        return getAllSites("ACTIVE");
    }

    @Transactional(readOnly = true)
    public List<SiteDto> getAllSites(String status) {
        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<Site> sites;
        String username = null;
        boolean isInvestigator = false;
        boolean isLabTech = false;

        if (auth != null) {
            username = auth.getName();
            isInvestigator = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
            isLabTech = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_LAB_TECHNICIAN"));

            if (isInvestigator || isLabTech) {
                User currentUser = userRepository.findByUsername(username).orElse(null);
                if (currentUser != null && currentUser.getAssignedSite() != null) {
                    sites = List.of(currentUser.getAssignedSite());
                } else {
                    sites = List.of();
                }
            } else {
                sites = siteRepository.findAll();
            }
        } else {
            sites = siteRepository.findAll();
        }

        List<SiteDto> result = new java.util.ArrayList<>();
        for (Site site : sites) {
            List<SiteAllocation> allocations = siteAllocationRepository.findBySite(site);
            
            if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                try {
                    SiteStatus targetStatus = SiteStatus.valueOf(status.toUpperCase());
                    allocations = allocations.stream()
                            .filter(allocation -> allocation.getStatus() == targetStatus)
                            .collect(Collectors.toList());
                } catch (IllegalArgumentException e) {
                    throw new BadRequestException("Invalid status filter: " + status + ". Allowed values: ACTIVE, INACTIVE, COMPLETED, ALL");
                }
            }

            if (allocations.isEmpty()) {
                result.add(mapSiteAndAllocationToDto(site, null));
            } else {
                for (SiteAllocation allocation : allocations) {
                    if (isInvestigator && username != null) {
                        if (allocation.getInvestigator() != null
                                && username.equals(allocation.getInvestigator().getUsername())) {
                            result.add(mapSiteAndAllocationToDto(site, allocation));
                        }
                    } else {
                        result.add(mapSiteAndAllocationToDto(site, allocation));
                    }
                }
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<SiteDto> getDeletedSites() {
        return siteRepository.findAllDeleted().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteSite(String siteId) {
        log.info("deleteSite called for siteId: {}", siteId);
        Site site = siteRepository.findById(siteId)
                .orElseThrow(() -> new ResourceNotFoundException("Site not found with ID: " + siteId));

        // Constraint: Cannot delete a site if an active protocol is assigned to it
        List<Protocol> assignedProtocols = protocolRepository.findBySitesSiteId(siteId);
        boolean hasActiveProtocol = assignedProtocols.stream()
                .anyMatch(p -> p != null && !p.isDeleted() && ProtocolStatus.ACTIVE == p.getStatus());

        if (hasActiveProtocol) {
            log.warn("deleteSite failed: Site {} has active protocol(s) assigned to it.", siteId);
            throw new BadRequestException("Cannot delete site '" + site.getName() + "' (" + siteId + ") because it has active protocol(s) assigned to it.");
        }

        String suffix = "_d_" + java.util.UUID.randomUUID().toString().substring(0, 8);
        String name = site.getName();
        if (name != null) {
            if (name.length() + suffix.length() > 100) {
                name = name.substring(0, 100 - suffix.length());
            }
            site.setName(name + suffix);
        }

        site.setDeleted(true);
        site.setDeletedAt(java.time.LocalDateTime.now());
        site.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        siteRepository.save(site);
        log.info("Site deleted successfully: ID: {}", siteId);
        auditLogService.log("SITE_DELETE", "Deleted clinical site ID: " + siteId);
    }

    private void validateInvestigatorRole(User user) {
        if (!RoleName.ROLE_INVESTIGATOR.equals(user.getRole().getName())) {
            throw new BadRequestException("User " + user.getUsername() + " does not have investigator privileges.");
        }
    }

    private SiteDto mapToDto(Site site) {
        // Filter: Fetch only active allocations to configure mapping baseline correctly
        List<SiteAllocation> activeAllocations = siteAllocationRepository.findBySite(site).stream()
                .filter(allocation -> allocation.getStatus() == SiteStatus.ACTIVE)
                .collect(Collectors.toList());

        SiteAllocation firstAllocation = activeAllocations.stream().findFirst().orElse(null);
        return mapSiteAndAllocationToDto(site, firstAllocation);
    }

    private SiteDto mapSiteAndAllocationToDto(Site site, SiteAllocation allocation) {
        String protocolId = null;
        String protocolTitle = null;
        List<SiteDto.AssignedProtocolDto> assignedProtocolsList = new java.util.ArrayList<>();

        if (allocation != null) {
            List<Protocol> protocols = protocolRepository.findBySitesSiteId(site.getSiteId());
            if (protocols != null && !protocols.isEmpty()) {
                List<Protocol> matchingProtocols = protocols.stream()
                        .filter(pr -> pr.getAllocations().stream()
                                .anyMatch(alc -> alc.getAllocationId().equals(allocation.getAllocationId())))
                        .collect(Collectors.toList());

                for (Protocol pr : matchingProtocols) {
                    assignedProtocolsList.add(SiteDto.AssignedProtocolDto.builder()
                            .protocolId(pr.getProtocolId())
                            .title(pr.getTitle())
                            .build());
                }

                if (!matchingProtocols.isEmpty()) {
                    protocolId = matchingProtocols.get(0).getProtocolId();
                    protocolTitle = matchingProtocols.get(0).getTitle();
                }
            }
        }

        User investigator = allocation != null ? allocation.getInvestigator() : null;

        return SiteDto.builder()
                .allocationId(allocation != null ? allocation.getAllocationId() : null)
                .siteId(site.getSiteId())
                .name(site.getName())
                .location(site.getLocation())
                .status(site.getStatus())
                .investigatorId(investigator != null ? investigator.getId() : null)
                .investigatorName(
                        investigator != null ? (investigator.getFirstName() + " " + investigator.getLastName()) : "Deleted User")
                .protocolId(protocolId)
                .protocolTitle(protocolTitle)
                .assignedProtocols(assignedProtocolsList)
                .build();
    }

    @Transactional(readOnly = true)
    public List<SiteAllocationDto> getSiteAllocations(String investigatorId, String status) {
        log.debug("getSiteAllocations called with investigatorId: {}, status: {}", investigatorId, status);
        List<SiteAllocation> allocations;
        if (investigatorId != null && !investigatorId.isBlank()) {
            User investigator = userRepository.findById(investigatorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Investigator not found with ID: " + investigatorId));
            allocations = siteAllocationRepository.findByInvestigator(investigator);
        } else {
            allocations = siteAllocationRepository.findAll();
        }

        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            SiteStatus targetStatus;
            try {
                targetStatus = SiteStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid status filter: " + status + ". Allowed values: ACTIVE, INACTIVE, ALL");
            }
            allocations = allocations.stream()
                    .filter(a -> a.getStatus() == targetStatus)
                    .collect(Collectors.toList());
        }

        return allocations.stream().map(a -> SiteAllocationDto.builder()
                .allocationId(a.getAllocationId())
                .siteId(a.getSite() != null ? a.getSite().getSiteId() : null)
                .siteName(a.getSite() != null ? a.getSite().getName() : null)
                .investigatorId(a.getInvestigator() != null ? a.getInvestigator().getId() : null)
                .investigatorName(a.getInvestigator() != null ? a.getInvestigator().getFirstName() + " " + a.getInvestigator().getLastName() : null)
                .status(a.getStatus())
                .build()
        ).collect(Collectors.toList());
    }
}