package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.LabResultDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.LabResultRepository;
import com.lifesci360.repository.SampleRepository;
import com.lifesci360.repository.UserRepository;
import com.lifesci360.repository.SiteRepository;
import com.lifesci360.repository.ProtocolRepository;
import com.lifesci360.repository.PatientRepository;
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
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LabResultServiceTest {

    @Mock
    private LabResultRepository labResultRepository;
    @Mock
    private SampleRepository sampleRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private LabResultService labResultService;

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

    // Tests LabResultService.addResult()
    @Test
    void shouldAddResultSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        
        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .protocol(protocol)
                .patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build())
                .status(SampleStatus.ANALYZED)
                .collectedBy("investigator1")
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        LabResult result = LabResult.builder()
                .resultId("RES-0001")
                .sample(sample)
                .testType("CBC")
                .resultValue("Normal")
                .status(LabResultStatus.PENDING)
                .build();
        when(labResultRepository.save(any(LabResult.class))).thenReturn(result);

        LabResultDto dto = LabResultDto.builder()
                .sampleId("SMP-0001")
                .testType("CBC")
                .resultValue("Normal")
                .severity(Severity.NORMAL)
                .build();

        LabResultDto response = labResultService.addResult(dto);
        assertNotNull(response);
        assertEquals("RES-0001", response.getResultId());
        verify(auditLogService).log(eq("LAB_RESULT_ADD"), anyString());
    }

    // Tests LabResultService.addResult()
    @Test
    void shouldThrowBadRequestWhenSampleRejected() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.REJECTED).build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        LabResultDto dto = LabResultDto.builder().sampleId("SMP-0001").severity(Severity.NORMAL).build();
        assertThrows(BadRequestException.class, () -> labResultService.addResult(dto));
    }

    // Tests LabResultService.getResultById()
    @Test
    void shouldGetResultByIdSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.PENDING).build();

        when(labResultRepository.findById("RES-0001")).thenReturn(Optional.of(result));

        LabResultDto dto = labResultService.getResultById("RES-0001");
        assertNotNull(dto);
        assertEquals("RES-0001", dto.getResultId());
    }

    // Tests LabResultService.getResultsBySample()
    @Test
    void shouldGetResultsBySampleSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));
        when(labResultRepository.findBySampleSampleId("SMP-0001")).thenReturn(Collections.emptyList());

        List<LabResultDto> results = labResultService.getResultsBySample("SMP-0001");
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    // Tests LabResultService.getResultsByStatus()
    @Test
    void shouldGetResultsByStatusSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.PENDING).build();

        when(labResultRepository.findAccessibleForInvestigator(LabResultStatus.PENDING, null, null, null, null, "investigator1"))
                .thenReturn(Collections.singletonList(result));

        List<LabResultDto> list = labResultService.getResultsByStatus(LabResultStatus.PENDING);
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    // Tests LabResultService.reviewResult()
    @Test
    void shouldReviewResultSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.PENDING).build();

        when(labResultRepository.findById("RES-0001")).thenReturn(Optional.of(result));
        when(labResultRepository.save(any(LabResult.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LabResultDto response = labResultService.reviewResult("RES-0001", LabResultStatus.APPROVED, "Reviewed successfully");
        assertNotNull(response);
        assertEquals(LabResultStatus.APPROVED, response.getStatus());
        verify(auditLogService).log(eq("LAB_RESULT_REVIEW"), anyString());
    }

    // Tests LabResultService.addResult()
    @Test
    void shouldTriggerCriticalNotificationWhenSeverityIsCritical() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .protocol(protocol)
                .patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build())
                .status(SampleStatus.ANALYZED)
                .collectedBy("investigator1")
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));
        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(investigator));

        LabResult result = LabResult.builder()
                .resultId("RES-0001")
                .sample(sample)
                .testType("CBC")
                .resultValue("12.5")
                .severity(Severity.CRITICAL)
                .status(LabResultStatus.PENDING)
                .build();
        when(labResultRepository.save(any(LabResult.class))).thenReturn(result);

        LabResultDto dto = LabResultDto.builder()
                .sampleId("SMP-0001")
                .testType("CBC")
                .resultValue("12.5")
                .severity(Severity.CRITICAL)
                .build();

        LabResultDto response = labResultService.addResult(dto);
        assertNotNull(response);
        assertEquals(Severity.CRITICAL, response.getSeverity());
        verify(notificationService, atLeastOnce()).sendNotificationToUser(eq(investigator), anyString(), anyString(), eq("CRITICAL"));
    }

    // Tests LabResultService.getResultsByProtocol()
    @Test
    void shouldGetResultsByProtocolSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.APPROVED).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(labResultRepository.findAccessibleForInvestigator(null, "PRT-0001", null, null, null, "investigator1"))
                .thenReturn(Collections.singletonList(result));

        List<LabResultDto> results = labResultService.getResultsByProtocol("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("RES-0001", results.get(0).getResultId());
    }

    // Tests LabResultService.getResultsByProtocol()
    @Test
    void shouldDenyProtocolResultsForUnassignedInvestigator() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> labResultService.getResultsByProtocol("PRT-0001"));
    }

    // Tests LabResultService.getResultsByPatient()
    @Test
    void shouldGetResultsByPatientSuccessfully() {
        mockAuthentication("admin1", "ROLE_ADMIN");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(new ArrayList<>()).build();
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.STORED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.APPROVED).build();

        when(patientRepository.findById("SUBJ-0001")).thenReturn(Optional.of(patient));
        when(labResultRepository.findAvailable(null, null, "SUBJ-0001", null, null)).thenReturn(Collections.singletonList(result));

        List<LabResultDto> results = labResultService.getResultsByPatient("SUBJ-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests LabResultService.getResultsBySite()
    @Test
    void shouldGetResultsBySiteSuccessfullyForAdmin() {
        mockAuthentication("admin1", "ROLE_ADMIN");

        Site site = Site.builder().siteId("STE-0001").name("Site A").build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(new ArrayList<>()).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).status(SampleStatus.ANALYZED).collectedBy("tech1").build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.APPROVED).build();

        when(siteRepository.findById("STE-0001")).thenReturn(Optional.of(site));
        when(labResultRepository.findAvailable(null, null, null, "STE-0001", null)).thenReturn(Collections.singletonList(result));

        List<LabResultDto> results = labResultService.getResultsBySite("STE-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests LabResultService.getResultsByInvestigator()
    @Test
    void shouldGetResultsByInvestigatorSuccessfully() {
        mockAuthentication("admin1", "ROLE_ADMIN");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.APPROVED).build();

        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(investigator));
        when(labResultRepository.findAvailable(null, null, null, null, "investigator1")).thenReturn(Collections.singletonList(result));

        List<LabResultDto> results = labResultService.getResultsByInvestigator("investigator1");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    private Protocol sharedProtocol(String site1, String site2) {
        User inv1 = User.builder().username("investigator1").build();
        User inv2 = User.builder().username("investigator2").build();
        SiteAllocation a1 = SiteAllocation.builder().site(Site.builder().siteId(site1).build()).investigator(inv1).build();
        SiteAllocation a2 = SiteAllocation.builder().site(Site.builder().siteId(site2).build()).investigator(inv2).build();
        return Protocol.builder().protocolId("PRT-0001").allocations(java.util.List.of(a1, a2)).build();
    }

    // Two investigators on the same protocol AND same site may access each other's lab results.
    @Test
    void shouldAllowColleagueSameSiteToAccessResultsByPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0001");
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).enrolledBy("investigator1").build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.APPROVED).build();

        when(patientRepository.findById("SUBJ-0001")).thenReturn(Optional.of(patient));
        when(labResultRepository.findAccessibleForInvestigator(null, null, "SUBJ-0001", null, null, "investigator2"))
                .thenReturn(Collections.singletonList(result));

        List<LabResultDto> results = labResultService.getResultsByPatient("SUBJ-0001");
        assertEquals(1, results.size());
    }

    // Same protocol but a different site must be denied.
    @Test
    void shouldDenyColleagueDifferentSiteResultsByPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0002");
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("SUBJ-0001")).thenReturn(Optional.of(patient));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> labResultService.getResultsByPatient("SUBJ-0001"));
    }

    // Tests LabResultService.getResultsByInvestigator()
    @Test
    void shouldDenyInvestigatorQueryingAnotherInvestigator() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        User target = User.builder().username("investigator1").build();
        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(target));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> labResultService.getResultsByInvestigator("investigator1"));
    }

    // Tests LabResultService.reviewResult()
    @Test
    void shouldReviewResultWithSeveritySuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.PENDING).build();

        when(labResultRepository.findById("RES-0001")).thenReturn(Optional.of(result));
        when(labResultRepository.save(any(LabResult.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LabResultDto response = labResultService.reviewResult("RES-0001", LabResultStatus.APPROVED, "Reviewed successfully", Severity.CRITICAL);
        assertNotNull(response);
        assertEquals(LabResultStatus.APPROVED, response.getStatus());
        assertEquals(Severity.CRITICAL, response.getSeverity());
        verify(auditLogService).log(eq("LAB_RESULT_REVIEW"), anyString());
    }

    @Test
    void shouldAllowLabTechSameSiteToQueryInvestigator() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site = Site.builder().siteId("STE-0001").build();
        User tech = User.builder().username("tech1").assignedSite(site).build();
        User investigator = User.builder().username("investigator1").assignedSite(site).build();

        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));
        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(investigator));

        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).site(site).status(SiteStatus.ACTIVE).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build()).status(SampleStatus.ANALYZED).build();
        LabResult result = LabResult.builder().resultId("RES-0001").sample(sample).status(LabResultStatus.APPROVED).build();

        when(labResultRepository.findAvailable(null, null, null, "STE-0001", "investigator1")).thenReturn(Collections.singletonList(result));

        List<LabResultDto> results = labResultService.getResultsByInvestigator("investigator1");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    @Test
    void shouldDenyLabTechDifferentSiteToQueryInvestigator() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site1 = Site.builder().siteId("STE-0001").build();
        Site site2 = Site.builder().siteId("STE-0002").build();
        User tech = User.builder().username("tech1").assignedSite(site1).build();
        User investigator = User.builder().username("investigator1").assignedSite(site2).build();

        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));
        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(investigator));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> labResultService.getResultsByInvestigator("investigator1"));
    }
}
