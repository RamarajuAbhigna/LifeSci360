package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.VisitDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VisitServiceTest {

    @Mock
    private VisitRepository visitRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private VisitService visitService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    private void mockAuthentication(String username, String role) {
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getName()).thenReturn(username);
        List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority(role));
        lenient().doReturn(authorities).when(authentication).getAuthorities();
        SecurityContextHolder.setContext(securityContext);
    }

    // Tests VisitService.scheduleVisit()
    @Test
    void shouldScheduleVisitSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").enrollmentStatus(PatientStatus.ACTIVE).build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        when(visitRepository.existsByPatientPatientIdAndProtocolProtocolIdAndVisitNameIgnoreCaseAndVisitDate(any(), any(), any(), any())).thenReturn(false);

        Visit visit = Visit.builder()
                .visitId("VIS-0001")
                .patient(patient)
                .protocol(protocol)
                .visitName("Follow-up")
                .visitDate(LocalDate.now().plusDays(5))
                .status(VisitStatus.SCHEDULED)
                .build();
        when(visitRepository.save(any(Visit.class))).thenReturn(visit);

        VisitDto dto = VisitDto.builder()
                .patientId("PAT-0001")
                .visitName("Follow-up")
                .visitDate(LocalDate.now().plusDays(5))
                .status(VisitStatus.SCHEDULED)
                .build();

        VisitDto response = visitService.scheduleVisit(dto);
        assertNotNull(response);
        assertEquals("VIS-0001", response.getVisitId());
        verify(auditLogService).log(eq("VISIT_SCHEDULE"), anyString());
    }

    // Tests VisitService.scheduleVisit()
    @Test
    void shouldThrowBadRequestWhenSchedulingInPast() {
        VisitDto dto = VisitDto.builder()
                .patientId("PAT-0001")
                .visitDate(LocalDate.now().minusDays(5))
                .build();
        assertThrows(BadRequestException.class, () -> visitService.scheduleVisit(dto));
    }

    // Tests VisitService.getVisitById()
    @Test
    void shouldGetVisitByIdSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();

        when(visitRepository.findById("VIS-0001")).thenReturn(Optional.of(visit));

        VisitDto response = visitService.getVisitById("VIS-0001");
        assertNotNull(response);
        assertEquals("VIS-0001", response.getVisitId());
    }

    // Tests VisitService.getAllVisits()
    @Test
    void shouldGetAllVisitsSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();

        when(visitRepository.findAccessibleForInvestigator(null, "investigator1")).thenReturn(Collections.singletonList(visit));

        List<VisitDto> results = visitService.getAllVisits();
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests VisitService.getVisitsByPatient()
    @Test
    void shouldGetVisitsByPatientSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();
        when(visitRepository.findByPatientPatientId("PAT-0001")).thenReturn(Collections.singletonList(visit));

        List<VisitDto> results = visitService.getVisitsByPatient("PAT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests VisitService.getVisitsByProtocol()
    @Test
    void shouldGetVisitsByProtocolSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();
        when(visitRepository.findByProtocolProtocolId("PRT-0001")).thenReturn(Collections.singletonList(visit));

        List<VisitDto> results = visitService.getVisitsByProtocol("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests VisitService.getVisitsByStatus()
    @Test
    void shouldGetVisitsByStatusSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();

        when(visitRepository.findAccessibleForInvestigator(VisitStatus.SCHEDULED, "investigator1")).thenReturn(Collections.singletonList(visit));

        List<VisitDto> results = visitService.getVisitsByStatus(VisitStatus.SCHEDULED);
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests VisitService.updateVisit()
    @Test
    void shouldUpdateVisitSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).status(VisitStatus.SCHEDULED).visitName("Original Name").visitDate(LocalDate.now().plusDays(5)).build();

        when(visitRepository.findById("VIS-0001")).thenReturn(Optional.of(visit));
        when(visitRepository.findByPatientPatientId("PAT-0001")).thenReturn(Collections.singletonList(visit));
        when(visitRepository.save(any(Visit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VisitDto dto = VisitDto.builder()
                .visitName("Updated Name")
                .visitDate(LocalDate.now().plusDays(10))
                .status(VisitStatus.RESCHEDULED)
                .build();

        VisitDto response = visitService.updateVisit("VIS-0001", dto);
        assertNotNull(response);
        assertEquals("Updated Name", response.getVisitName());
        verify(auditLogService).log(eq("VISIT_RESCHEDULE"), anyString());
    }

    // Tests VisitService.updateVisitStatus()
    @Test
    void shouldUpdateVisitStatusSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).status(VisitStatus.SCHEDULED).build();

        when(visitRepository.findById("VIS-0001")).thenReturn(Optional.of(visit));
        when(visitRepository.save(any(Visit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VisitDto response = visitService.updateVisitStatus("VIS-0001", VisitStatus.COMPLETED, "Completed notes");
        assertNotNull(response);
        assertEquals(VisitStatus.COMPLETED, response.getStatus());
        verify(auditLogService).log(eq("VISIT_STATUS_UPDATE"), anyString());
    }

    private Protocol sharedProtocol(String site1, String site2) {
        User inv1 = User.builder().username("investigator1").build();
        User inv2 = User.builder().username("investigator2").build();
        SiteAllocation a1 = SiteAllocation.builder().site(Site.builder().siteId(site1).build()).investigator(inv1).build();
        SiteAllocation a2 = SiteAllocation.builder().site(Site.builder().siteId(site2).build()).investigator(inv2).build();
        return Protocol.builder().protocolId("PRT-0001").allocations(java.util.List.of(a1, a2)).build();
    }

    // Two investigators on the same protocol AND same site may access each other's visits.
    @Test
    void shouldAllowColleagueSameSiteToAccessVisitsByPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0001");
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();
        when(visitRepository.findByPatientPatientId("PAT-0001")).thenReturn(Collections.singletonList(visit));

        List<VisitDto> results = visitService.getVisitsByPatient("PAT-0001");
        assertEquals(1, results.size());
    }

    // Same protocol but a different site must be denied.
    @Test
    void shouldDenyColleagueDifferentSiteVisitsByPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0002");
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> visitService.getVisitsByPatient("PAT-0001"));
    }

    // Tests VisitService.deleteVisit()
    @Test
    void shouldDeleteVisitSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).build();

        when(visitRepository.findById("VIS-0001")).thenReturn(Optional.of(visit));

        assertDoesNotThrow(() -> visitService.deleteVisit("VIS-0001"));
        verify(visitRepository).save(any(Visit.class));
        verify(auditLogService).log(eq("VISIT_DELETE"), anyString());
    }

    @Test
    void shouldRescheduleVisitSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).status(VisitStatus.SCHEDULED).visitName("Followup").visitDate(LocalDate.now().plusDays(2)).build();

        when(visitRepository.findById("VIS-0001")).thenReturn(Optional.of(visit));
        when(visitRepository.findByPatientPatientId("PAT-0001")).thenReturn(Collections.singletonList(visit));
        when(visitRepository.save(any(Visit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VisitDto response = visitService.updateVisitStatus("VIS-0001", VisitStatus.RESCHEDULED, "Reschedule notes", LocalDate.now().plusDays(10));
        assertNotNull(response);
        assertEquals(VisitStatus.RESCHEDULED, response.getStatus());
        assertEquals(LocalDate.now().plusDays(10), response.getVisitDate());
        verify(auditLogService).log(eq("VISIT_RESCHEDULE"), anyString());
    }

    @Test
    void shouldThrowBadRequestWhenReschedulingToPastDate() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Visit visit = Visit.builder().visitId("VIS-0001").patient(patient).protocol(protocol).status(VisitStatus.SCHEDULED).visitName("Followup").visitDate(LocalDate.now().plusDays(2)).build();

        when(visitRepository.findById("VIS-0001")).thenReturn(Optional.of(visit));

        assertThrows(BadRequestException.class, () -> visitService.updateVisitStatus("VIS-0001", VisitStatus.RESCHEDULED, "Reschedule notes", LocalDate.now().minusDays(1)));
    }

    @Test
    void shouldThrowBadRequestWhenSchedulingVisitOutsideProtocolDuration() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .startDate(LocalDate.now().plusDays(5))
                .endDate(LocalDate.now().plusDays(20))
                .allocations(Collections.singletonList(allocation))
                .build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").enrollmentStatus(PatientStatus.ACTIVE).build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        // Visit date is before protocol start date
        VisitDto dtoBefore = VisitDto.builder()
                .patientId("PAT-0001")
                .visitName("Early Visit")
                .visitDate(LocalDate.now().plusDays(2))
                .build();
        assertThrows(BadRequestException.class, () -> visitService.scheduleVisit(dtoBefore));

        // Visit date is after protocol end date
        VisitDto dtoAfter = VisitDto.builder()
                .patientId("PAT-0001")
                .visitName("Late Visit")
                .visitDate(LocalDate.now().plusDays(25))
                .build();
        assertThrows(BadRequestException.class, () -> visitService.scheduleVisit(dtoAfter));
    }

    @Test
    void shouldGetDeletedVisitsSuccessfully() {
        Visit deletedVisit = Visit.builder()
                .visitId("VIS-9999")
                .visitName("Deleted Visit")
                .status(VisitStatus.CANCELLED)
                .build();
        when(visitRepository.findAllDeleted()).thenReturn(Collections.singletonList(deletedVisit));

        List<com.lifesci360.dto.VisitDto> results = visitService.getDeletedVisits();
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("VIS-9999", results.get(0).getVisitId());
        assertEquals("Deleted Visit", results.get(0).getVisitName());
    }
}
