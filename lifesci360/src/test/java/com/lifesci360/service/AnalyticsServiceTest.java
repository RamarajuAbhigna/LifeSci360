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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private KPIReportRepository kpiReportRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private SampleRepository sampleRepository;
    @Mock
    private VisitRepository visitRepository;
    @Mock
    private LabResultRepository labResultRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private SiteAllocationRepository siteAllocationRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AnalyticsService analyticsService;

    // Tests AnalyticsService.getStudyProgressDashboard()
    @Test
    void shouldGetStudyProgressDashboard() {
        when(protocolRepository.findByStatus(ProtocolStatus.ACTIVE)).thenReturn(Collections.singletonList(new Protocol()));
        when(protocolRepository.findByStatus(ProtocolStatus.COMPLETED)).thenReturn(Collections.emptyList());
        when(protocolRepository.findByStatus(ProtocolStatus.SUSPENDED)).thenReturn(Collections.emptyList());

        Site site = Site.builder().siteId("STE-0001").name("Site A").build();
        User user = User.builder().username("investigator1").assignedSite(site).build();
        Patient patient = Patient.builder().enrolledBy("investigator1").build();
        when(patientRepository.findAll()).thenReturn(Collections.singletonList(patient));
        when(userRepository.findAll()).thenReturn(Collections.singletonList(user));
        StudyProgressDashboardDto dashboard = analyticsService.getStudyProgressDashboard();

        assertNotNull(dashboard);
        assertEquals(1, dashboard.getActiveStudies());
        assertEquals(0, dashboard.getCompletedStudies());
        assertEquals(0, dashboard.getSuspendedStudies());
        assertEquals(1L, dashboard.getSitePerformance().get("Site A"));
    }

    // Tests AnalyticsService.validateScope()
    @Test
    void shouldValidateScopeSuccessfully() {
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(Protocol.builder().protocolId("PRT-0001").build()));
        when(siteRepository.findById("STE-0001")).thenReturn(Optional.of(Site.builder().siteId("STE-0001").build()));
        when(siteAllocationRepository.findById("ALC-0001")).thenReturn(Optional.of(SiteAllocation.builder().allocationId("ALC-0001").build()));

        assertDoesNotThrow(() -> analyticsService.validateScope("GLOBAL"));
        assertDoesNotThrow(() -> analyticsService.validateScope("PRT-0001"));
        assertDoesNotThrow(() -> analyticsService.validateScope("STE-0001"));
        assertDoesNotThrow(() -> analyticsService.validateScope("ALC-0001"));
    }

    // Tests AnalyticsService.validateScope()
    @Test
    void shouldThrowExceptionWhenScopeIsInvalid() {
        assertThrows(BadRequestException.class, () -> analyticsService.validateScope("INVALID"));
    }

    // Tests AnalyticsService.getKPISummary()
    @Test
    void shouldGetKPISummaryGlobal() {
        when(protocolRepository.findAll()).thenReturn(Collections.emptyList());
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());

        KPISummaryDto summary = analyticsService.getKPISummary("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(summary);
        assertEquals(0.0, summary.getEnrollmentRate());
    }

    // Tests AnalyticsService.getKPISummary()
    @Test
    void shouldGetKPISummaryWithProtocolScope() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(new ArrayList<>()).status(ProtocolStatus.ACTIVE).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        Patient patient = Patient.builder().protocol(protocol).enrollmentStatus(PatientStatus.ENROLLED).build();
        when(patientRepository.findAll()).thenReturn(Collections.singletonList(patient));
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());

        KPISummaryDto summary = analyticsService.getKPISummary("PRT-0001", null, null, null, null, null, null, null, null, null);
        assertNotNull(summary);
        assertEquals(2.0, summary.getEnrollmentRate()); // 1/50 * 100
    }

    // Tests AnalyticsService.getKPISummary()
    @Test
    void shouldGetKPISummaryWithAllocationScope() {
        Site site = Site.builder().siteId("STE-0001").build();
        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().allocationId("ALC-0001").site(site).investigator(investigator).build();

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).status(ProtocolStatus.ACTIVE).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));

        when(siteAllocationRepository.findById("ALC-0001")).thenReturn(Optional.of(allocation));
        Patient patient = Patient.builder().protocol(protocol).enrolledBy("investigator1").enrollmentStatus(PatientStatus.ACTIVE).build();

        when(patientRepository.findAll()).thenReturn(Collections.singletonList(patient));
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());

        KPISummaryDto summary = analyticsService.getKPISummary("ALC-0001", null, null, null, null, null, null, null, null, null);
        assertNotNull(summary);
        assertEquals(2.0, summary.getEnrollmentRate());
    }

    // Tests AnalyticsService.getKPISummary()
    @Test
    void shouldCalculateKPISummaryWithOverdueVisits() {
        when(protocolRepository.findAll()).thenReturn(Collections.emptyList());
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());

        Visit completed = Visit.builder().status(VisitStatus.COMPLETED).visitDate(LocalDate.now().minusDays(5)).build();
        Visit missed = Visit.builder().status(VisitStatus.MISSED).visitDate(LocalDate.now().minusDays(3)).build();
        Visit overdue = Visit.builder().status(VisitStatus.SCHEDULED).visitDate(LocalDate.now().minusDays(1)).build();
        Visit future = Visit.builder().status(VisitStatus.SCHEDULED).visitDate(LocalDate.now().plusDays(2)).build();

        when(visitRepository.findAll()).thenReturn(java.util.Arrays.asList(completed, missed, overdue, future));

        KPISummaryDto summary = analyticsService.getKPISummary("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(summary);
        assertEquals(33.3, summary.getComplianceScore());
        assertEquals(25.0, summary.getVisitCompletionRate());
    }

    // Tests AnalyticsService.getKPISummary() — protocol progress defaults to 0% (not 100%) when a protocol has no visits
    @Test
    void shouldReportZeroProtocolProgressWhenNoVisits() {
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").title("Trial One")
                .allocations(new ArrayList<>()).status(ProtocolStatus.ACTIVE).build();
        when(protocolRepository.findAll()).thenReturn(Collections.singletonList(protocol));
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        Patient patient = Patient.builder().protocol(protocol).enrollmentStatus(PatientStatus.ENROLLED).build();
        when(patientRepository.findAll()).thenReturn(Collections.singletonList(patient));
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());

        KPISummaryDto summary = analyticsService.getKPISummary("PRT-0001", null, null, null, null, null, null, null, null, null);
        assertNotNull(summary.getProtocolProgressList());
        assertEquals(1, summary.getProtocolProgressList().size());
        assertEquals(0.0, summary.getProtocolProgressList().get(0).getProgress());
    }

    // Tests AnalyticsService.getTrendData()
    @Test
    void shouldGetTrendData() {
        Patient patient = Patient.builder().enrolledDate(LocalDate.of(2025, 1, 15)).build();
        when(patientRepository.findAll()).thenReturn(Collections.singletonList(patient));
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());

        TrendDataDto trends = analyticsService.getTrendData();
        assertNotNull(trends);
        assertEquals(12, trends.getEnrollmentTrends().size());
        assertEquals(1L, trends.getEnrollmentTrends().get(0).get("enrollments")); // Jan
    }

    // Tests AnalyticsService.createReport()
    @Test
    void shouldCreateReportSuccessfully() {
        when(protocolRepository.findAll()).thenReturn(Collections.emptyList());
        when(patientRepository.findAll()).thenReturn(Collections.emptyList());
        when(sampleRepository.findAll()).thenReturn(Collections.emptyList());
        when(visitRepository.findAll()).thenReturn(Collections.emptyList());
        when(labResultRepository.findAll()).thenReturn(Collections.emptyList());

        KPIReport savedReport = KPIReport.builder().reportId("REP-0001").scope("GLOBAL").metrics("{}").generatedDate(LocalDateTime.now()).build();
        when(kpiReportRepository.save(any(KPIReport.class))).thenReturn(savedReport);

        KPIReportDto reportDto = analyticsService.createReport("GLOBAL", null, null, null, null, null, null, null, null, null);
        assertNotNull(reportDto);
        assertEquals("REP-0001", reportDto.getReportId());
        verify(auditLogService).log(eq("KPI_REPORT_CREATE"), anyString());
    }

    // Tests AnalyticsService.getReportById()
    @Test
    void shouldGetReportByIdSuccessfully() {
        KPIReport report = KPIReport.builder().reportId("REP-0001").scope("GLOBAL").metrics("{}").generatedDate(LocalDateTime.now()).build();
        when(kpiReportRepository.findById("REP-0001")).thenReturn(Optional.of(report));

        KPIReportDto reportDto = analyticsService.getReportById("REP-0001");
        assertNotNull(reportDto);
        assertEquals("REP-0001", reportDto.getReportId());
    }

    // Tests AnalyticsService.getReportById()
    @Test
    void shouldThrowNotFoundWhenReportDoesNotExist() {
        when(kpiReportRepository.findById("REP-0001")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> analyticsService.getReportById("REP-0001"));
    }

    // Tests AnalyticsService.searchReports()
    @Test
    void shouldSearchReportsSuccessfully() {
        KPIReport report = KPIReport.builder().reportId("REP-0001").scope("GLOBAL").metrics("{}").generatedDate(LocalDateTime.now()).build();
        when(kpiReportRepository.findAllByOrderByGeneratedDateDesc()).thenReturn(Collections.singletonList(report));

        List<KPIReportDto> reports = analyticsService.searchReports("GLOBAL");
        assertNotNull(reports);
        assertEquals(1, reports.size());
    }

    // Tests AnalyticsService.exportReportCsv()
    @Test
    void shouldExportReportCsvSuccessfully() {
        KPIReport report = KPIReport.builder().reportId("REP-0001").scope("GLOBAL").metrics("{\"enrollmentRate\":10.0}").generatedDate(LocalDateTime.now()).build();
        when(kpiReportRepository.findById("REP-0001")).thenReturn(Optional.of(report));

        String csv = analyticsService.exportReportCsv("REP-0001");
        assertNotNull(csv);
        assertTrue(csv.contains("REP-0001"));
    }

}
