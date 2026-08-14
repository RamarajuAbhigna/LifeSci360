package com.lifesci360.service;

import com.lifesci360.constant.ProtocolStatus;

import com.lifesci360.constant.RoleName;

import com.lifesci360.constant.SiteStatus;

import com.lifesci360.constant.VisitStatus;

import com.lifesci360.model.Protocol;

import com.lifesci360.model.SiteAllocation;

import com.lifesci360.model.User;

import com.lifesci360.model.Visit;

import com.lifesci360.repository.ProtocolRepository;

import com.lifesci360.repository.SiteAllocationRepository;

import com.lifesci360.repository.UserRepository;

import com.lifesci360.repository.VisitRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.context.event.ApplicationReadyEvent;

import org.springframework.context.event.EventListener;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import java.time.LocalDate;

import java.util.*;



@Service

@Slf4j

public class SystemNotificationService {



    private final ProtocolRepository protocolRepository;

    private final VisitRepository visitRepository;

    private final SiteAllocationRepository siteAllocationRepository;

    private final UserRepository userRepository;

    private final NotificationService notificationService;



    public SystemNotificationService(ProtocolRepository protocolRepository,

                                     VisitRepository visitRepository,

                                     SiteAllocationRepository siteAllocationRepository,

                                     UserRepository userRepository,

                                     NotificationService notificationService) {

        this.protocolRepository = protocolRepository;

        this.visitRepository = visitRepository;

        this.siteAllocationRepository = siteAllocationRepository;

        this.userRepository = userRepository;

        this.notificationService = notificationService;

    }



    /**

     * Run system notification checks on startup and periodically (every 1 hour).

     */

    @EventListener(ApplicationReadyEvent.class)

    public void onStartup() {

        log.info("SystemNotificationService: Running initial system health & event notification check...");

        checkSystemEvents();

    }



    @Scheduled(cron = "0 0 * * * *") // Every hour

    public void scheduledCheck() {

        log.info("SystemNotificationService: Running scheduled system health & event notification check...");

        checkSystemEvents();

    }



    @Transactional

    public void checkSystemEvents() {

        checkActiveProtocolsMissingInvestigator();

        checkActiveProtocolsMissingLabTech();

        checkOverdueVisits();

        checkProtocolsNearingEndDate();

    }



    /**

     * 1. Alert for Active Protocols with no active Investigator assigned.

     */

    @Transactional

    public void checkActiveProtocolsMissingInvestigator() {

        List<Protocol> activeProtocols = protocolRepository.findByStatus(ProtocolStatus.ACTIVE);

        for (Protocol protocol : activeProtocols) {

            boolean hasActiveInvestigator = false;

            if (protocol.getAllocations() != null) {

                for (SiteAllocation alloc : protocol.getAllocations()) {

                    if (alloc.getStatus() == SiteStatus.ACTIVE && alloc.getInvestigator() != null 

                            && alloc.getInvestigator().getStatus() == com.lifesci360.constant.UserStatus.ACTIVE) {

                        hasActiveInvestigator = true;

                        break;

                    }

                }

            }

            if (!hasActiveInvestigator) {

                String title = "ALERT: Active Protocol Missing Investigator - " + protocol.getProtocolId();

                String message = "Active Protocol '" + protocol.getTitle() + "' (" + protocol.getProtocolId() 

                        + ") has no active Investigator assigned. Please allocate a site with an active investigator.";

                notificationService.sendNotificationToRole(RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, "PROTOCOL");

                notificationService.sendNotificationToRole(RoleName.ROLE_ADMIN, title, message, "PROTOCOL");

            }

        }

    }



    /**

     * 2. Alert for Active Protocols with no active Lab Technician assigned.

     */

    @Transactional

    public void checkActiveProtocolsMissingLabTech() {

        List<Protocol> activeProtocols = protocolRepository.findByStatus(ProtocolStatus.ACTIVE);

        for (Protocol protocol : activeProtocols) {

            boolean hasActiveLabTech = false;

            if (protocol.getAllocations() != null) {

                for (SiteAllocation alloc : protocol.getAllocations()) {

                    if (alloc.getStatus() == SiteStatus.ACTIVE && alloc.getSite() != null) {

                        List<User> siteUsers = userRepository.findByAssignedSite(alloc.getSite());
                        for (User u : siteUsers) {
                            if (u.getRole() != null && u.getRole().getName() == RoleName.ROLE_LAB_TECHNICIAN 
                                    && u.getStatus() == com.lifesci360.constant.UserStatus.ACTIVE) {
                                hasActiveLabTech = true;
                                break;
                            }

                        }

                    }

                    if (hasActiveLabTech) break;

                }

            }

            if (!hasActiveLabTech) {

                String title = "ALERT: Active Protocol Missing Lab Technician - " + protocol.getProtocolId();

                String message = "Active Protocol '" + protocol.getTitle() + "' (" + protocol.getProtocolId() 

                        + ") has no active Lab Technician assigned to its active sites. Biological sample processing may be delayed.";

                notificationService.sendNotificationToRole(RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, "PROTOCOL");

                notificationService.sendNotificationToRole(RoleName.ROLE_ADMIN, title, message, "PROTOCOL");

            }

        }

    }



    /**

     * 3. Alert for Overdue Visits (visitDate < today and status is SCHEDULED).

     */

    @Transactional

    public void checkOverdueVisits() {

        List<Visit> scheduledVisits = visitRepository.findByStatus(VisitStatus.SCHEDULED);

        LocalDate today = LocalDate.now();

        for (Visit visit : scheduledVisits) {

            if (visit.getVisitDate() != null && visit.getVisitDate().isBefore(today)) {

                String patientName = visit.getPatient() != null ? visit.getPatient().getName() : "Unknown Patient";

                String patientId = visit.getPatient() != null ? visit.getPatient().getPatientId() : "N/A";

                String title = "OVERDUE VISIT: " + visit.getVisitId() + " - " + patientName;

                String message = "Visit '" + visit.getVisitName() + "' for Patient " + patientName + " (" + patientId 

                        + ") was scheduled for " + visit.getVisitDate() + " and is now OVERDUE. Please reschedule or mark as missed.";

                

                // Notify CTM

                notificationService.sendNotificationToRole(RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, "VISIT");

                

                // Notify Investigator / Enroller

                if (visit.getPatient() != null && visit.getPatient().getEnrolledBy() != null) {

                    userRepository.findByUsername(visit.getPatient().getEnrolledBy()).ifPresent(enroller -> {

                        notificationService.sendNotificationToUser(enroller, title, message, "VISIT");

                    });

                }

            }

        }

    }



    /**

     * 4. Alert for Active Protocols nearing End Date (within 30 days).

     */

    @Transactional

    public void checkProtocolsNearingEndDate() {

        List<Protocol> activeProtocols = protocolRepository.findByStatus(ProtocolStatus.ACTIVE);

        LocalDate today = LocalDate.now();

        LocalDate thirtyDaysLater = today.plusDays(30);

        for (Protocol protocol : activeProtocols) {

            if (protocol.getEndDate() != null && !protocol.getEndDate().isBefore(today) && !protocol.getEndDate().isAfter(thirtyDaysLater)) {

                String title = "PROTOCOL MILESTONE: Protocol Nearing End Date - " + protocol.getProtocolId();

                String message = "Active Protocol '" + protocol.getTitle() + "' (" + protocol.getProtocolId() 

                        + ") is nearing its scheduled end date of " + protocol.getEndDate() + ". Ensure all patient visits and sample analyses are finalized.";

                

                notificationService.sendNotificationToRole(RoleName.ROLE_CLINICAL_TRIAL_MANAGER, title, message, "PROTOCOL");

                

                if (protocol.getAllocations() != null) {

                    for (SiteAllocation alloc : protocol.getAllocations()) {

                        if (alloc.getInvestigator() != null) {

                            notificationService.sendNotificationToUser(alloc.getInvestigator(), title, message, "PROTOCOL");

                        }

                    }

                }

            }

        }

    }

}

