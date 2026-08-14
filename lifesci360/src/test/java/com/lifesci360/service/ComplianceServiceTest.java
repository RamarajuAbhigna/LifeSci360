package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.*;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComplianceServiceTest {

    @Mock
    private ComplianceReportRepository complianceReportRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private VisitRepository visitRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private LabResultRepository labResultRepository;
    @Mock
    private SampleRepository sampleRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private SiteAllocationRepository siteAllocationRepository;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ComplianceService complianceService;

    // Tests ComplianceService.validateScope()
    @Test
    void shouldValidateScopeSuccessfully() {
        assertDoesNotThrow(() -> complianceService.validateScope("GLOBAL"));
        
        Protocol protocol = new Protocol();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        assertDoesNotThrow(() -> complianceService.validateScope("PRT-0001"));
        
        Site site = new Site();
        when(siteRepository.findById("STE-0001")).thenReturn(Optional.of(site));
        assertDoesNotThrow(() -> complianceService.validateScope("STE-0001"));

        SiteAllocation allocation = new SiteAllocation();
        when(siteAllocationRepository.findById("ALC-0001")).thenReturn(Optional.of(allocation));
        assertDoesNotThrow(() -> complianceService.validateScope("ALC-0001"));
    }

    // Tests ComplianceService.validateScope()
    @Test
    void shouldThrowBadRequestOnInvalidScope() {
        assertThrows(BadRequestException.class, () -> complianceService.validateScope("INVALID-SCOPE"));
    }

    // Tests ComplianceService.getComplianceDashboard()
    @Test
    void shouldGetComplianceDashboardGlobal() {
        when(protocolRepository.findAll()).thenReturn(Collections.emptyList());
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        ComplianceDashboardDto dashboard = complianceService.getComplianceDashboard("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(dashboard);
        assertEquals(0.0, dashboard.getOverallComplianceScore());
        assertEquals(0, dashboard.getActiveStudiesCount());
    }

    // Tests ComplianceService.getComplianceDashboard()
    @Test
    void shouldCalculateComplianceScoreWithOverdueVisits() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());

        Visit completed = Visit.builder().status(VisitStatus.COMPLETED).protocol(protocol).visitDate(java.time.LocalDate.now().minusDays(5)).build();
        Visit missed = Visit.builder().status(VisitStatus.MISSED).protocol(protocol).visitDate(java.time.LocalDate.now().minusDays(3)).build();
        Visit overdue = Visit.builder().status(VisitStatus.SCHEDULED).protocol(protocol).visitDate(java.time.LocalDate.now().minusDays(1)).build();
        Visit future = Visit.builder().status(VisitStatus.SCHEDULED).protocol(protocol).visitDate(java.time.LocalDate.now().plusDays(2)).build();

        when(visitRepository.findAll()).thenReturn(java.util.Arrays.asList(completed, missed, overdue, future));
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        ComplianceDashboardDto dashboard = complianceService.getComplianceDashboard("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(dashboard);
        // Score = 100 - (1 overdue * 2.0) - (1 missed * 3.0) = 95.0
        assertEquals(95.0, dashboard.getOverallComplianceScore());
        assertEquals(1, dashboard.getProtocolAdherenceMetrics().size());
        assertEquals(33.3, dashboard.getProtocolAdherenceMetrics().get("PRT-0001"));
    }

    // Tests ComplianceService.searchAuditLogs()
    @Test
    void shouldSearchAuditLogsSuccessfully() {
        AuditLog auditLog = AuditLog.builder()
                .id("AUD-0001")
                .action("CREATE_PROTOCOL")
                .performedBy("admin")
                .performedAt(LocalDateTime.now())
                .build();
        when(auditLogRepository.search(eq("admin"), isNull(), eq("PROTOCOL"), eq("CREATE"), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(auditLog)));

        Page<AuditLogDto> logsPage = complianceService.searchAuditLogs("admin", null, "PROTOCOL", "CREATE", null, null, Pageable.unpaged());
        assertNotNull(logsPage);
        assertEquals(1, logsPage.getContent().size());
    }

    // Tests ComplianceService.createReport()
    @Test
    void shouldCreateReportSuccessfully() {
        when(protocolRepository.findAll()).thenReturn(Collections.emptyList());
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        ComplianceReport savedReport = ComplianceReport.builder()
                .reportId("REP-0001")
                .scope("GLOBAL")
                .metrics("{}")
                .generatedDate(LocalDateTime.now())
                .build();
        when(complianceReportRepository.save(any(ComplianceReport.class))).thenReturn(savedReport);

        ComplianceReportDto dto = complianceService.createReport("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(dto);
        assertEquals("REP-0001", dto.getReportId());
        verify(auditLogService).log(eq("COMPLIANCE_REPORT_CREATE"), anyString());
    }

    // Tests ComplianceService.getReportById()
    @Test
    void shouldGetReportByIdSuccessfully() {
        ComplianceReport report = ComplianceReport.builder()
                .reportId("REP-0001")
                .scope("GLOBAL")
                .metrics("{}")
                .generatedDate(LocalDateTime.now())
                .build();
        when(complianceReportRepository.findById("REP-0001")).thenReturn(Optional.of(report));

        ComplianceReportDto dto = complianceService.getReportById("REP-0001");
        assertNotNull(dto);
        assertEquals("REP-0001", dto.getReportId());
    }

    // Tests ComplianceService.getReportById()
    @Test
    void shouldThrowNotFoundWhenReportDoesNotExist() {
        when(complianceReportRepository.findById("REP-0001")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> complianceService.getReportById("REP-0001"));
    }

    // Tests ComplianceService.searchReports()
    @Test
    void shouldSearchReportsSuccessfully() {
        ComplianceReport report = ComplianceReport.builder()
                .reportId("REP-0001")
                .scope("GLOBAL")
                .metrics("{}")
                .generatedDate(LocalDateTime.now())
                .build();
        when(complianceReportRepository.findAllByOrderByGeneratedDateDesc()).thenReturn(Collections.singletonList(report));

        List<ComplianceReportDto> list = complianceService.searchReports("GLOBAL");
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    // Tests ComplianceService.exportReportCsv()
    @Test
    void shouldExportReportCsvSuccessfully() {
        ComplianceReport report = ComplianceReport.builder()
                .reportId("REP-0001")
                .scope("GLOBAL")
                .metrics("{}")
                .generatedDate(LocalDateTime.now())
                .build();
        when(complianceReportRepository.findById("REP-0001")).thenReturn(Optional.of(report));

        String csv = complianceService.exportReportCsv("REP-0001");
        assertNotNull(csv);
        assertTrue(csv.contains("REP-0001"));
    }

    // Tests ComplianceService.getComplianceDashboard()
    @Test
    void shouldCalculateStatusAsCompliantWhenNoIssuesAndHighScore() {
        when(protocolRepository.findAll()).thenReturn(Collections.emptyList());
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        // Standard setup with one active protocol to trigger scores without returning fallback
        List<ProtocolDocument> docs = Collections.singletonList(new ProtocolDocument());
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).documents(docs).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));

        ComplianceDashboardDto dashboard = complianceService.getComplianceDashboard("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(dashboard);
        assertEquals(100.0, dashboard.getOverallComplianceScore());
        assertEquals("COMPLIANT", dashboard.getComplianceStatus());
    }

    // Tests ComplianceService.getComplianceDashboard()
    @Test
    void shouldCalculateStatusAsPartiallyCompliantWithMediumIssues() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));
        
        // To get PARTIALLY_COMPLIANT, score must be < 90. 4 missed visits = -12 points.
        Visit missed1 = Visit.builder().status(VisitStatus.MISSED).protocol(protocol).build();
        Visit missed2 = Visit.builder().status(VisitStatus.MISSED).protocol(protocol).build();
        Visit missed3 = Visit.builder().status(VisitStatus.MISSED).protocol(protocol).build();
        Visit missed4 = Visit.builder().status(VisitStatus.MISSED).protocol(protocol).build();
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(java.util.Arrays.asList(missed1, missed2, missed3, missed4));
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        ComplianceDashboardDto dashboard = complianceService.getComplianceDashboard("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(dashboard);
        assertEquals("PARTIALLY_COMPLIANT", dashboard.getComplianceStatus());
    }

    // Tests ComplianceService.getComplianceDashboard()
    @Test
    void shouldCalculateStatusAsNonCompliantWithHighIssues() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));
        
        // To get NON_COMPLIANT, score must be < 70. 11 missed visits = -33 points.
        List<Visit> visits = new java.util.ArrayList<>();
        for(int i=0; i<11; i++) {
            visits.add(Visit.builder().status(VisitStatus.MISSED).protocol(protocol).build());
        }
        when(visitRepository.findAll()).thenReturn(visits);
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        ComplianceDashboardDto dashboard = complianceService.getComplianceDashboard("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(dashboard);
        assertEquals("NON_COMPLIANT", dashboard.getComplianceStatus());
    }

}
