package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.SampleDto;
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
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SampleServiceTest {

    @Mock
    private SampleRepository sampleRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private PatientRepository patientRepository;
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
    private SampleService sampleService;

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

    @Test
    void shouldRegisterSampleSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User investigator = User.builder().username("investigator1").assignedSite(site).build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).site(site).status(SiteStatus.ACTIVE).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").enrollmentStatus(PatientStatus.ACTIVE).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(investigator));

        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .protocol(protocol)
                .patient(patient)
                .site(site)
                .status(SampleStatus.REQUESTED)
                .createdAt(LocalDateTime.now())
                .build();
        when(sampleRepository.save(any(Sample.class))).thenReturn(sample);

        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .sampleType("BLOOD")
                .build();

        SampleDto result = sampleService.registerSample(dto);
        assertNotNull(result);
        assertEquals("SMP-0001", result.getSampleId());
        assertEquals("STE-0001", result.getSiteId());
        assertEquals(SampleStatus.REQUESTED, result.getStatus());
        verify(auditLogService).log(eq("SAMPLE_REGISTER"), anyString());
    }

    @Test
    void shouldThrowBadRequestWhenPatientNotActive() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User investigator = User.builder().username("investigator1").assignedSite(site).build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).site(site).status(SiteStatus.ACTIVE).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").enrollmentStatus(PatientStatus.WITHDRAWN).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("investigator1")).thenReturn(Optional.of(investigator));

        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .build();

        assertThrows(BadRequestException.class, () -> sampleService.registerSample(dto));
    }

    @Test
    void shouldSearchSamplesSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.COLLECTED).build();

        when(sampleRepository.searchAccessibleForInvestigator("BLOOD", SampleStatus.COLLECTED, null, null, "investigator1"))
                .thenReturn(Collections.singletonList(sample));

        List<SampleDto> results = sampleService.searchSamples("BLOOD", SampleStatus.COLLECTED);
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    @Test
    void shouldGetSampleByIdSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.COLLECTED).build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        SampleDto result = sampleService.getSampleById("SMP-0001");
        assertNotNull(result);
        assertEquals("SMP-0001", result.getSampleId());
    }

    @Test
    void shouldGetSamplesByPatientSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.COLLECTED).build();
        when(sampleRepository.findByPatientPatientId("PAT-0001")).thenReturn(Collections.singletonList(sample));

        List<SampleDto> results = sampleService.getSamplesByPatient("PAT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    @Test
    void shouldGetSamplesByProtocolSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.COLLECTED).build();
        when(sampleRepository.searchAccessibleForInvestigator(null, null, "PRT-0001", null, "investigator1"))
                .thenReturn(Collections.singletonList(sample));

        List<SampleDto> results = sampleService.getSamplesByProtocol("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }
    @Test
    void shouldUpdateStatusSuccessfully() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User tech = User.builder().username("tech1").assignedSite(site).build();
        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).build();
        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .protocol(protocol)
                .patient(patient)
                .site(site)
                .status(SampleStatus.REQUESTED)
                .createdAt(LocalDateTime.now())
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));
        when(sampleRepository.save(any(Sample.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SampleDto result = sampleService.updateStatus("SMP-0001", SampleStatus.COLLECTED);
        assertNotNull(result);
        assertEquals(SampleStatus.COLLECTED, result.getStatus());
        assertEquals(LocalDate.now(), result.getCollectedDate());
        verify(auditLogService).log(eq("SAMPLE_STATUS_UPDATE"), anyString());
    }

    @Test
    void shouldThrowBadRequestOnInvalidTransition() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User tech = User.builder().username("tech1").assignedSite(site).build();
        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));

        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .site(site)
                .status(SampleStatus.REQUESTED)
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        assertThrows(BadRequestException.class, () -> sampleService.updateStatus("SMP-0001", SampleStatus.PROCESSING));
    }
    private Protocol sharedProtocol(String site1, String site2) {
        User inv1 = User.builder().username("investigator1").build();
        User inv2 = User.builder().username("investigator2").build();
        SiteAllocation a1 = SiteAllocation.builder().site(Site.builder().siteId(site1).build()).investigator(inv1).status(com.lifesci360.constant.SiteStatus.ACTIVE).build();
        SiteAllocation a2 = SiteAllocation.builder().site(Site.builder().siteId(site2).build()).investigator(inv2).status(com.lifesci360.constant.SiteStatus.ACTIVE).build();
        return Protocol.builder().protocolId("PRT-0001").allocations(java.util.List.of(a1, a2)).build();
    }

    @Test
    void shouldAllowColleagueSameSiteToAccessSamplesByPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0001");
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        Sample sample = Sample.builder().sampleId("SMP-0001").protocol(protocol).patient(patient).status(SampleStatus.COLLECTED).build();
        when(sampleRepository.findByPatientPatientId("PAT-0001")).thenReturn(Collections.singletonList(sample));

        List<SampleDto> results = sampleService.getSamplesByPatient("PAT-0001");
        assertEquals(1, results.size());
    }

    @Test
    void shouldDenyColleagueDifferentSiteSamplesByPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0002");
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> sampleService.getSamplesByPatient("PAT-0001"));
    }

    @Test
    void shouldThrowBadRequestWhenSampleCollectedBeforeCreation() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User tech = User.builder().username("tech1").assignedSite(site).build();
        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));

        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .site(site)
                .status(SampleStatus.REQUESTED)
                .createdAt(LocalDateTime.now().plusDays(2))
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        assertThrows(BadRequestException.class, () -> sampleService.updateStatus("SMP-0001", SampleStatus.COLLECTED));
    }
    @Test
    void shouldThrowBadRequestWhenSampleCreatedOutsideProtocolDuration() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User investigator = User.builder().username("investigator1").assignedSite(site).build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).site(site).status(SiteStatus.ACTIVE).build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .status(ProtocolStatus.ACTIVE)
                .startDate(LocalDate.now().plusDays(1)) // starts tomorrow
                .endDate(LocalDate.now().plusDays(30))
                .allocations(Collections.singletonList(allocation))
                .build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").enrollmentStatus(PatientStatus.ACTIVE).build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .sampleType("BLOOD")
                .build();

        assertThrows(BadRequestException.class, () -> sampleService.registerSample(dto));
    }

    @Test
    void shouldThrowAccessDeniedWhenLabTechTriesToCreateSample() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .sampleType("BLOOD")
                .build();

        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> sampleService.registerSample(dto));
    }

    @Test
    void shouldThrowAccessDeniedWhenLabTechFromDifferentSiteTriesToAccessSample() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site1 = Site.builder().siteId("STE-0001").name("Site 1").build();
        Site site2 = Site.builder().siteId("STE-0002").name("Site 2").build();
        User tech = User.builder().username("tech1").assignedSite(site1).build();

        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));

        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .site(site2)
                .status(SampleStatus.REQUESTED)
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));
        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> sampleService.getSampleById("SMP-0001"));
    }

    @Test
    void shouldThrowBadRequestWhenSampleCreatedWithStatus() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");
        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .sampleType("BLOOD")
                .status(SampleStatus.COLLECTED)
                .build();
        assertThrows(BadRequestException.class, () -> sampleService.registerSample(dto));
    }

    @Test
    void shouldThrowBadRequestWhenSampleCreatedWithCollectedBy() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");
        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .sampleType("BLOOD")
                .collectedBy("tech1")
                .build();
        assertThrows(BadRequestException.class, () -> sampleService.registerSample(dto));
    }

    @Test
    void shouldThrowBadRequestWhenSampleCreatedWithCollectedDate() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");
        SampleDto dto = SampleDto.builder()
                .protocolId("PRT-0001")
                .patientId("PAT-0001")
                .sampleType("BLOOD")
                .collectedDate(LocalDate.now())
                .build();
        assertThrows(BadRequestException.class, () -> sampleService.registerSample(dto));
    }

    @Test
    void shouldAllowLabTechToUpdateStatusOfOwnSample() {
        mockAuthentication("tech1", "ROLE_LAB_TECHNICIAN");

        Site site = Site.builder().siteId("STE-0001").name("Site Alpha").build();
        User tech = User.builder().username("tech1").assignedSite(site).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrollmentStatus(PatientStatus.ACTIVE).build();
        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .protocol(protocol)
                .patient(patient)
                .site(site)
                .status(SampleStatus.REQUESTED)
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech));
        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));
        when(sampleRepository.save(any(Sample.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SampleDto result = sampleService.updateStatus("SMP-0001", SampleStatus.COLLECTED);
        assertNotNull(result);
        assertEquals(SampleStatus.COLLECTED, result.getStatus());
        assertEquals("tech1", result.getCollectedBy());
        assertEquals(LocalDate.now(), result.getCollectedDate());
        verify(auditLogService).log(eq("SAMPLE_STATUS_UPDATE"), anyString());
    }

    @Test
    void shouldDenyInvestigatorUpdatingSampleStatus() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .status(SampleStatus.REQUESTED)
                .build();

        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> sampleService.updateStatus("SMP-0001", SampleStatus.COLLECTED));
    }

    @Test
    void shouldThrowAccessDeniedWhenUnauthorizedRoleTriesToUpdateStatus() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");
        Site site = Site.builder().siteId("STE-0001").name("Site 1").build();
        Sample sample = Sample.builder()
                .sampleId("SMP-0001")
                .site(site)
                .status(SampleStatus.REQUESTED)
                .build();
        when(sampleRepository.findById("SMP-0001")).thenReturn(Optional.of(sample));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> sampleService.updateStatus("SMP-0001", SampleStatus.COLLECTED));
    }
}
