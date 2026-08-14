package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.*;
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

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProtocolServiceTest {

    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private ProtocolStepRepository protocolStepRepository;
    @Mock
    private ProtocolDocumentRepository protocolDocumentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SiteAllocationRepository siteAllocationRepository;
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
    private ProtocolService protocolService;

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

    // Tests ProtocolService.createProtocol()
    @Test
    void shouldCreateProtocolSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .build();
        when(protocolRepository.save(any(Protocol.class))).thenReturn(protocol);

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Screening")
                .dayNumber(1)
                .build();

        ProtocolDto dto = ProtocolDto.builder()
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now().plusDays(30))
                .steps(Collections.singletonList(stepDto))
                .build();

        ProtocolDto result = protocolService.createProtocol(dto);
        assertNotNull(result);
        assertEquals("PRT-0001", result.getProtocolId());
        verify(auditLogService).log(eq("PROTOCOL_CREATE"), anyString());
    }

    // Tests ProtocolService.getProtocolById()
    @Test
    void shouldGetProtocolByIdSuccessfully() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").title("Phase I Oncology").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolDto result = protocolService.getProtocolById("PRT-0001");
        assertNotNull(result);
        assertEquals("PRT-0001", result.getProtocolId());
    }

    // Tests ProtocolService.searchProtocols()
    @Test
    void shouldSearchProtocolsSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").title("Phase I Oncology").build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));

        List<ProtocolDto> results = protocolService.searchProtocols(null, null, null, null);
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests ProtocolService.updateProtocol()
    @Test
    void shouldUpdateProtocolSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        ProtocolStep step = ProtocolStep.builder().stepNumber(1).build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .createdBy("scientist1")
                .steps(new ArrayList<>(Collections.singletonList(step)))
                .build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(protocolRepository.save(any(Protocol.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Screening")
                .dayNumber(1)
                .build();

        ProtocolDto dto = ProtocolDto.builder()
                .title("Updated Title")
                .phase("PHASE_I")
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now().plusDays(30))
                .steps(Collections.singletonList(stepDto))
                .build();

        ProtocolDto result = protocolService.updateProtocol("PRT-0001", dto);
        assertNotNull(result);
        assertEquals("Updated Title", result.getTitle());
    }

    // Tests ProtocolService.deleteProtocol()
    @Test
    void shouldDeleteProtocolSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.SUSPENDED).title("Phase I Oncology").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        assertDoesNotThrow(() -> protocolService.deleteProtocol("PRT-0001"));
        verify(protocolRepository).save(any(Protocol.class));
        verify(auditLogService).log(eq("PROTOCOL_DELETE"), anyString());
    }

    // Tests ProtocolService.addStep()
    @Test
    void shouldAddStepSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        ProtocolStep step = ProtocolStep.builder().stepNumber(1).build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .phase("PHASE_I")
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .status(ProtocolStatus.ACTIVE)
                .createdBy("scientist1")
                .steps(new ArrayList<>(Collections.singletonList(step)))
                .build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolStep newStep = ProtocolStep.builder().stepId("STP-0002").stepNumber(2).build();
        when(protocolStepRepository.save(any(ProtocolStep.class))).thenReturn(newStep);

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(2)
                .visitName("Screening")
                .dayNumber(1)
                .description("Initial Screening")
                .testRequired(false)
                .build();

        ProtocolStepDto result = protocolService.addStep("PRT-0001", stepDto);
        assertNotNull(result);
        assertEquals(2, result.getStepNumber());
    }

    // Tests ProtocolService.updateStep()
    @Test
    void shouldUpdateStepSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .phase("PHASE_I")
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .status(ProtocolStatus.ACTIVE)
                .createdBy("scientist1")
                .build();
        ProtocolStep step = ProtocolStep.builder().protocol(protocol).stepId("STP-0001").stepNumber(1).build();
        protocol.setSteps(new ArrayList<>(Collections.singletonList(step)));

        when(protocolStepRepository.findById("STP-0001")).thenReturn(Optional.of(step));
        when(protocolStepRepository.save(any(ProtocolStep.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Updated Visit")
                .dayNumber(1)
                .build();

        ProtocolStepDto result = protocolService.updateStep("PRT-0001", "STP-0001", stepDto);
        assertNotNull(result);
        assertEquals("Updated Visit", result.getVisitName());
    }

    // Tests ProtocolService.deleteStep()
    @Test
    void shouldDeleteStepSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).createdBy("scientist1").build();
        ProtocolStep step1 = ProtocolStep.builder().protocol(protocol).stepId("STP-0001").stepNumber(1).build();
        ProtocolStep step2 = ProtocolStep.builder().protocol(protocol).stepId("STP-0002").stepNumber(2).build();
        protocol.setSteps(new ArrayList<>(Arrays.asList(step1, step2)));

        when(protocolStepRepository.findById("STP-0001")).thenReturn(Optional.of(step1));

        assertDoesNotThrow(() -> protocolService.deleteStep("PRT-0001", "STP-0001"));
        verify(protocolStepRepository).save(any(ProtocolStep.class));
    }

    // Tests ProtocolService.addDocumentMetadata()
    @Test
    void shouldUploadDocumentSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").createdBy("scientist1").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolDocument doc = ProtocolDocument.builder()
                .documentId("DOC-0001")
                .protocol(protocol)
                .version("1.0")
                .fileName("file.pdf")
                .contentType("application/pdf")
                .fileSize(100L)
                .documentData(new byte[]{1, 2, 3})
                .build();
        when(protocolDocumentRepository.save(any(ProtocolDocument.class))).thenReturn(doc);

        ProtocolDocumentDto result = protocolService.uploadDocument("PRT-0001", "1.0", "file.pdf", "application/pdf", 100L, new byte[]{1, 2, 3});
        assertNotNull(result);
        assertEquals("file.pdf", result.getFileName());
    }

    // Tests ProtocolService.getDocuments()
    @Test
    void shouldGetDocumentsSuccessfully() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        ProtocolDocumentDto docDto = ProtocolDocumentDto.builder().documentId("DOC-0001").fileName("file.pdf").build();
        when(protocolDocumentRepository.findMetadataByProtocolId("PRT-0001")).thenReturn(Collections.singletonList(docDto));

        List<ProtocolDocumentDto> results = protocolService.getDocuments("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests ProtocolService.transitionProtocolStatus()
    @Test
    void shouldTransitionProtocolStatusSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .build();
        ProtocolStep step = ProtocolStep.builder().protocol(protocol).stepNumber(1).build();
        protocol.setSteps(new ArrayList<>(Collections.singletonList(step)));

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(protocolRepository.save(any(Protocol.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProtocolDto result = protocolService.transitionProtocolStatus("PRT-0001", ProtocolStatus.SUSPENDED);
        assertNotNull(result);
        assertEquals(ProtocolStatus.SUSPENDED, result.getStatus());
    }

    // Tests ProtocolService.assignSite()
    @Test
    void shouldAssignSiteSuccessfully() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).build();
        Site site = Site.builder().name("Boston Site").build();
        SiteAllocation allocation = SiteAllocation.builder().allocationId("ALC-0001").status(SiteStatus.ACTIVE).site(site).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(siteAllocationRepository.findById("ALC-0001")).thenReturn(Optional.of(allocation));
        when(protocolRepository.save(any(Protocol.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProtocolDto result = protocolService.assignSite("PRT-0001", "ALC-0001");
        assertNotNull(result);
        verify(auditLogService).log(eq("PROTOCOL_SITE_ASSIGN"), anyString());
    }

    // Tests ProtocolService.unassignSite()
    @Test
    void shouldUnassignSiteSuccessfully() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).build();
        Site site = Site.builder().name("Boston Site").build();
        SiteAllocation allocation = SiteAllocation.builder().allocationId("ALC-0001").status(SiteStatus.ACTIVE).site(site).build();
        protocol.getAllocations().add(allocation);

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(siteAllocationRepository.findById("ALC-0001")).thenReturn(Optional.of(allocation));
        when(protocolRepository.save(any(Protocol.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProtocolDto result = protocolService.unassignSite("PRT-0001", "ALC-0001");
        assertNotNull(result);
        verify(auditLogService).log(eq("PROTOCOL_SITE_UNASSIGN"), anyString());
    }

    // Tests ProtocolService.searchProtocols()
    @Test
    void shouldSearchProtocolsWithCriteriaSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").title("Phase I Oncology").build();
        when(protocolRepository.searchProtocols("Phase", "PHASE_I", ProtocolStatus.ACTIVE, "CODE"))
                .thenReturn(Collections.singletonList(protocol));

        List<ProtocolDto> results = protocolService.searchProtocols("Phase", "PHASE_I", ProtocolStatus.ACTIVE, "CODE");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests ProtocolService.getProtocolById()
    @Test
    void shouldThrowAccessDeniedWhenInvestigatorNotAssignedToProtocol() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Site site = Site.builder().siteId("STE-0001").name("Site 1").build();
        User otherInvestigator = User.builder().username("investigator2").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(otherInvestigator).status(SiteStatus.ACTIVE).site(site).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").title("Phase I Oncology").allocations(Collections.singletonList(allocation)).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> protocolService.getProtocolById("PRT-0001"));
    }

    // Tests ProtocolService.getProtocolById()
    @Test
    void shouldAllowAccessWhenInvestigatorAssignedToProtocol() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Site site = Site.builder().siteId("STE-0001").name("Site 1").build();
        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).status(SiteStatus.ACTIVE).site(site).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").title("Phase I Oncology").allocations(Collections.singletonList(allocation)).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolDto result = protocolService.getProtocolById("PRT-0001");
        assertNotNull(result);
        assertEquals("PRT-0001", result.getProtocolId());
    }

    // Tests ProtocolService.createProtocol() with date validation
    @Test
    void shouldCreateProtocolWithValidDatesSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now().plusDays(10))
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .build();
        when(protocolRepository.save(any(Protocol.class))).thenReturn(protocol);

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Screening")
                .dayNumber(1)
                .build();

        ProtocolDto dto = ProtocolDto.builder()
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now().plusDays(10))
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .steps(Collections.singletonList(stepDto))
                .build();

        ProtocolDto result = protocolService.createProtocol(dto);
        assertNotNull(result);
        assertEquals("PRT-0001", result.getProtocolId());
    }

    @Test
    void shouldThrowExceptionWhenEndDateBeforeToday() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Screening")
                .dayNumber(1)
                .build();

        ProtocolDto dto = ProtocolDto.builder()
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now().minusDays(1)) // Past end date
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .steps(Collections.singletonList(stepDto))
                .build();

        com.lifesci360.exception.ProtocolValidationException exception = assertThrows(
                com.lifesci360.exception.ProtocolValidationException.class,
                () -> protocolService.createProtocol(dto)
        );
        assertTrue(exception.getErrors().containsKey("endDate"));
        assertEquals("Protocol end date must be after the Protocol start date", exception.getErrors().get("endDate"));
    }

    @Test
    void shouldThrowExceptionWhenEndDateBeforeStartDate() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Screening")
                .dayNumber(1)
                .build();

        ProtocolDto dto = ProtocolDto.builder()
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .startDate(java.time.LocalDate.now().plusDays(5))
                .endDate(java.time.LocalDate.now().plusDays(2)) // End date before start date
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .steps(Collections.singletonList(stepDto))
                .build();

        com.lifesci360.exception.ProtocolValidationException exception = assertThrows(
                com.lifesci360.exception.ProtocolValidationException.class,
                () -> protocolService.createProtocol(dto)
        );
        assertTrue(exception.getErrors().containsKey("endDate"));
        assertEquals("Protocol end date must be after the Protocol start date", exception.getErrors().get("endDate"));
    }

    @Test
    void shouldCreateProtocolWithSameDayStartAndEndDateSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now()) // Same day
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .build();
        when(protocolRepository.save(any(Protocol.class))).thenReturn(protocol);

        ProtocolStepDto stepDto = ProtocolStepDto.builder()
                .stepNumber(1)
                .visitName("Screening")
                .dayNumber(1)
                .build();

        ProtocolDto dto = ProtocolDto.builder()
                .title("Phase I Oncology")
                .phase("PHASE_I")
                .startDate(java.time.LocalDate.now())
                .endDate(java.time.LocalDate.now())
                .status(ProtocolStatus.ACTIVE)
                .objective("Objective")
                .inclusionCriteria("Inclusion")
                .exclusionCriteria("Exclusion")
                .studyCode("COVAX-P1-TEST")
                .steps(Collections.singletonList(stepDto))
                .build();

        ProtocolDto result = protocolService.createProtocol(dto);
        assertNotNull(result);
        assertEquals("PRT-0001", result.getProtocolId());
     }

    @Test
    void shouldThrowBadRequestWhenDeletingActiveProtocol() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).title("Phase I Oncology").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        assertThrows(BadRequestException.class, () -> protocolService.deleteProtocol("PRT-0001"));
    }

    @Test
    void shouldDeleteSuspendedProtocolSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.SUSPENDED).title("Phase I Oncology").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(patientRepository.existsByProtocolProtocolId("PRT-0001")).thenReturn(false);

        assertDoesNotThrow(() -> protocolService.deleteProtocol("PRT-0001"));
        verify(protocolRepository).save(any(Protocol.class));
    }

    @Test
    void shouldUploadPdfDocumentSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).createdBy("scientist1").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolDocument doc = ProtocolDocument.builder()
                .documentId("DOC-0001")
                .protocol(protocol)
                .version("v1.0")
                .fileName("protocol.pdf")
                .contentType("application/pdf")
                .fileSize(100L)
                .documentData(new byte[]{1, 2, 3})
                .build();
        when(protocolDocumentRepository.save(any(ProtocolDocument.class))).thenReturn(doc);

        ProtocolDocumentDto result = protocolService.uploadDocument("PRT-0001", "v1.0", "protocol.pdf", "application/pdf", 100L, new byte[]{1, 2, 3});
        assertNotNull(result);
        assertEquals("DOC-0001", result.getDocumentId());
        assertEquals("application/pdf", result.getContentType());
        verify(auditLogService).log(eq("PROTOCOL_DOC_UPLOAD"), anyString());
    }

    @Test
    void shouldDownloadDocumentSuccessfully() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").build();
        ProtocolDocument doc = ProtocolDocument.builder()
                .documentId("DOC-0001")
                .protocol(protocol)
                .fileName("protocol.pdf")
                .contentType("application/pdf")
                .documentData(new byte[]{1, 2, 3})
                .build();
        when(protocolDocumentRepository.findById("DOC-0001")).thenReturn(Optional.of(doc));

        ProtocolDocument result = protocolService.getDocumentById("DOC-0001");
        assertNotNull(result);
        assertEquals("DOC-0001", result.getDocumentId());
        assertArrayEquals(new byte[]{1, 2, 3}, result.getDocumentData());
    }

    @Test
    void shouldDeleteDocumentSuccessfully() {
        mockAuthentication("scientist1", "ROLE_RESEARCH_SCIENTIST");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").createdBy("scientist1").build();
        ProtocolDocument doc = ProtocolDocument.builder()
                .documentId("DOC-0001")
                .protocol(protocol)
                .version("v1.0")
                .build();
        when(protocolDocumentRepository.findById("DOC-0001")).thenReturn(Optional.of(doc));

        assertDoesNotThrow(() -> protocolService.deleteDocument("PRT-0001", "DOC-0001"));
        verify(protocolDocumentRepository).save(any(ProtocolDocument.class));
        verify(auditLogService).log(eq("PROTOCOL_DOC_DELETE"), anyString());
    }

    @Test
    void shouldListDocumentsMetadataOnly() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolDocumentDto dto = ProtocolDocumentDto.builder()
                .documentId("DOC-0001")
                .version("v1.0")
                .fileName("protocol.pdf")
                .contentType("application/pdf")
                .build();
        when(protocolDocumentRepository.findMetadataByProtocolId("PRT-0001")).thenReturn(Collections.singletonList(dto));

        List<ProtocolDocumentDto> results = protocolService.getDocuments("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("DOC-0001", results.get(0).getDocumentId());
    }

    @Test
    void shouldThrowAccessDeniedWhenInvestigatorRetrieveDocumentsOfUnassignedProtocol() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(Collections.emptyList())
                .build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> protocolService.getDocuments("PRT-0001"));
    }

    @Test
    void shouldRetrieveDocumentsSuccessfullyWhenInvestigatorIsAssignedToProtocol() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder()
                .investigator(investigator)
                .status(SiteStatus.ACTIVE)
                .build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(Collections.singletonList(allocation))
                .build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        ProtocolDocumentDto dto = ProtocolDocumentDto.builder().documentId("DOC-0001").build();
        when(protocolDocumentRepository.findMetadataByProtocolId("PRT-0001")).thenReturn(Collections.singletonList(dto));

        List<ProtocolDocumentDto> results = protocolService.getDocuments("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    @Test
    void shouldThrowAccessDeniedWhenInvestigatorDownloadDocumentOfUnassignedProtocol() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(Collections.emptyList())
                .build();
        ProtocolDocument doc = ProtocolDocument.builder()
                .documentId("DOC-0001")
                .protocol(protocol)
                .build();
        when(protocolDocumentRepository.findById("DOC-0001")).thenReturn(Optional.of(doc));

        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> protocolService.getDocumentById("DOC-0001"));
    }

    @Test
    void shouldGetDeletedProtocolsSuccessfully() {
        Protocol deletedProtocol = Protocol.builder()
                .protocolId("PRT-9999")
                .title("Deleted Protocol")
                .status(ProtocolStatus.SUSPENDED)
                .build();
        when(protocolRepository.findAllDeleted()).thenReturn(Collections.singletonList(deletedProtocol));

        List<ProtocolDto> results = protocolService.getDeletedProtocols();
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("PRT-9999", results.get(0).getProtocolId());
        assertEquals("Deleted Protocol", results.get(0).getTitle());
    }
}
