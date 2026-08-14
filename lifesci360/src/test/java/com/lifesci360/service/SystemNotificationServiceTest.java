package com.lifesci360.service;

import com.lifesci360.constant.ProtocolStatus;
import com.lifesci360.constant.RoleName;
import com.lifesci360.constant.SiteStatus;
import com.lifesci360.constant.UserStatus;
import com.lifesci360.constant.VisitStatus;
import com.lifesci360.model.Patient;
import com.lifesci360.model.Protocol;
import com.lifesci360.model.Role;
import com.lifesci360.model.Site;
import com.lifesci360.model.SiteAllocation;
import com.lifesci360.model.User;
import com.lifesci360.model.Visit;
import com.lifesci360.repository.ProtocolRepository;
import com.lifesci360.repository.SiteAllocationRepository;
import com.lifesci360.repository.UserRepository;
import com.lifesci360.repository.VisitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SystemNotificationServiceTest {

    @Mock
    private ProtocolRepository protocolRepository;

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private SiteAllocationRepository siteAllocationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private SystemNotificationService systemNotificationService;

    @Test
    void shouldRunCheckSystemEventsOnStartup() {
        SystemNotificationService spyService = spy(systemNotificationService);
        doNothing().when(spyService).checkSystemEvents();

        spyService.onStartup();

        verify(spyService, times(1)).checkSystemEvents();
    }

    @Test
    void shouldRunCheckSystemEventsOnScheduledCheck() {
        SystemNotificationService spyService = spy(systemNotificationService);
        doNothing().when(spyService).checkSystemEvents();

        spyService.scheduledCheck();

        verify(spyService, times(1)).checkSystemEvents();
    }

    @Test
    void shouldTriggerNotificationWhenActiveProtocolIsMissingInvestigator() {
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Test Protocol")
                .status(ProtocolStatus.ACTIVE)
                .allocations(new ArrayList<>())
                .build();

        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE))
                .thenReturn(Collections.singletonList(protocol));

        systemNotificationService.checkActiveProtocolsMissingInvestigator();

        verify(notificationService, times(1)).sendNotificationToRole(
                eq(RoleName.ROLE_CLINICAL_TRIAL_MANAGER),
                contains("Missing Investigator"),
                anyString(),
                eq("PROTOCOL")
        );
        verify(notificationService, times(1)).sendNotificationToRole(
                eq(RoleName.ROLE_ADMIN),
                contains("Missing Investigator"),
                anyString(),
                eq("PROTOCOL")
        );
    }

    @Test
    void shouldNotTriggerNotificationWhenActiveProtocolHasActiveInvestigator() {
        User investigator = User.builder()
                .username("investigator1")
                .status(UserStatus.ACTIVE)
                .build();
        SiteAllocation allocation = SiteAllocation.builder()
                .status(SiteStatus.ACTIVE)
                .investigator(investigator)
                .build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Test Protocol")
                .status(ProtocolStatus.ACTIVE)
                .allocations(Collections.singletonList(allocation))
                .build();

        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE))
                .thenReturn(Collections.singletonList(protocol));

        systemNotificationService.checkActiveProtocolsMissingInvestigator();

        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldTriggerNotificationWhenActiveProtocolIsMissingLabTech() {
        Site site = Site.builder().siteId("STE-0001").name("Site A").build();
        SiteAllocation allocation = SiteAllocation.builder()
                .status(SiteStatus.ACTIVE)
                .site(site)
                .build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Test Protocol")
                .status(ProtocolStatus.ACTIVE)
                .allocations(Collections.singletonList(allocation))
                .build();

        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE))
                .thenReturn(Collections.singletonList(protocol));
        when(userRepository.findByAssignedSite(site))
                .thenReturn(Collections.emptyList()); // No lab techs at this site

        systemNotificationService.checkActiveProtocolsMissingLabTech();

        verify(notificationService, times(1)).sendNotificationToRole(
                eq(RoleName.ROLE_CLINICAL_TRIAL_MANAGER),
                contains("Missing Lab Technician"),
                anyString(),
                eq("PROTOCOL")
        );
        verify(notificationService, times(1)).sendNotificationToRole(
                eq(RoleName.ROLE_ADMIN),
                contains("Missing Lab Technician"),
                anyString(),
                eq("PROTOCOL")
        );
    }

    @Test
    void shouldNotTriggerNotificationWhenActiveProtocolHasActiveLabTech() {
        Site site = Site.builder().siteId("STE-0001").name("Site A").build();
        SiteAllocation allocation = SiteAllocation.builder()
                .status(SiteStatus.ACTIVE)
                .site(site)
                .build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Test Protocol")
                .status(ProtocolStatus.ACTIVE)
                .allocations(Collections.singletonList(allocation))
                .build();

        Role roleLabTech = new Role(null, RoleName.ROLE_LAB_TECHNICIAN);
        User labTech = User.builder()
                .username("labtech1")
                .role(roleLabTech)
                .status(UserStatus.ACTIVE)
                .build();

        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE))
                .thenReturn(Collections.singletonList(protocol));
        when(userRepository.findByAssignedSite(site))
                .thenReturn(Collections.singletonList(labTech));

        systemNotificationService.checkActiveProtocolsMissingLabTech();

        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldTriggerNotificationWhenVisitIsOverdue() {
        User enroller = User.builder().username("investigator1").build();
        Patient patient = Patient.builder()
                .patientId("PAT-0001")
                .name("John Doe")
                .enrolledBy("investigator1")
                .build();
        Visit visit = Visit.builder()
                .visitId("VIS-0001")
                .visitName("Week 2")
                .visitDate(LocalDate.now().minusDays(2))
                .status(VisitStatus.SCHEDULED)
                .patient(patient)
                .build();

        when(visitRepository.findByStatus(VisitStatus.SCHEDULED))
                .thenReturn(Collections.singletonList(visit));
        when(userRepository.findByUsername("investigator1"))
                .thenReturn(Optional.of(enroller));

        systemNotificationService.checkOverdueVisits();

        verify(notificationService, times(1)).sendNotificationToRole(
                eq(RoleName.ROLE_CLINICAL_TRIAL_MANAGER),
                contains("OVERDUE VISIT"),
                anyString(),
                eq("VISIT")
        );
        verify(notificationService, times(1)).sendNotificationToUser(
                eq(enroller),
                contains("OVERDUE VISIT"),
                anyString(),
                eq("VISIT")
        );
    }

    @Test
    void shouldNotTriggerNotificationWhenVisitIsScheduledInFuture() {
        Visit visit = Visit.builder()
                .visitId("VIS-0001")
                .visitName("Week 2")
                .visitDate(LocalDate.now().plusDays(2))
                .status(VisitStatus.SCHEDULED)
                .build();

        when(visitRepository.findByStatus(VisitStatus.SCHEDULED))
                .thenReturn(Collections.singletonList(visit));

        systemNotificationService.checkOverdueVisits();

        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldTriggerNotificationWhenProtocolIsNearingEndDate() {
        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder()
                .investigator(investigator)
                .build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Test Protocol")
                .status(ProtocolStatus.ACTIVE)
                .endDate(LocalDate.now().plusDays(15)) // Nearing (within 30 days)
                .allocations(Collections.singletonList(allocation))
                .build();

        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE))
                .thenReturn(Collections.singletonList(protocol));

        systemNotificationService.checkProtocolsNearingEndDate();

        verify(notificationService, times(1)).sendNotificationToRole(
                eq(RoleName.ROLE_CLINICAL_TRIAL_MANAGER),
                contains("PROTOCOL MILESTONE"),
                anyString(),
                eq("PROTOCOL")
        );
        verify(notificationService, times(1)).sendNotificationToUser(
                eq(investigator),
                contains("PROTOCOL MILESTONE"),
                anyString(),
                eq("PROTOCOL")
        );
    }

    @Test
    void shouldNotTriggerNotificationWhenProtocolEndDateIsFarInFuture() {
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Test Protocol")
                .status(ProtocolStatus.ACTIVE)
                .endDate(LocalDate.now().plusDays(45)) // Far in future (more than 30 days)
                .build();

        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE))
                .thenReturn(Collections.singletonList(protocol));

        systemNotificationService.checkProtocolsNearingEndDate();

        verifyNoInteractions(notificationService);
    }
}
