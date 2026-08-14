package com.lifesci360.controller;

import com.lifesci360.dto.KPISummaryDto;
import com.lifesci360.dto.StudyProgressDashboardDto;
import com.lifesci360.dto.TrendDataDto;
import com.lifesci360.dto.KPIReportDto;
import com.lifesci360.dto.ReportRequestDto;
import com.lifesci360.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
@Tag(name = "Analytics & Reporting", description = "Operational dashboards, KPI tracking, and trend analysis APIs")
@Slf4j
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get study progress dashboard (Admin, CTM, Data Manager, Regulatory Officer only)", description = "Retrieves active/completed/suspended counts and site performance details. Restricted to ADMIN, CLINICAL_TRIAL_MANAGER, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<StudyProgressDashboardDto> getDashboard() {
        return ResponseEntity.ok(analyticsService.getStudyProgressDashboard());
    }

    @GetMapping("/kpis")
    @Operation(summary = "Get KPI tracking summary (Admin, CTM, Data Manager, Regulatory Officer only)", description = "Retrieves enrollment, sample processing, visit completion rates, and turnaround times. "
            +
            "Optional query param 'scope' allows filtering metrics by: 'GLOBAL' (overall dashboard), " +
            "'PRT-XXXX' (specific Protocol ID), " +
            "'STE-XXXX' (specific Site ID), or " +
            "'ALC-XXXX' (specific Site Allocation ID). " +
            "Restricted to ADMIN, CLINICAL_TRIAL_MANAGER, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<KPISummaryDto> getKPISummary(
            @RequestParam(name = "scope", required = false) String scope,
            @RequestParam(name = "protocolId", required = false) String protocolId,
            @RequestParam(name = "siteId", required = false) String siteId,
            @RequestParam(name = "siteAllocationId", required = false) String siteAllocationId,
            @RequestParam(name = "investigator", required = false) String investigator,
            @RequestParam(name = "researchScientist", required = false) String researchScientist,
            @RequestParam(name = "patientId", required = false) String patientId,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(name = "status", required = false) String status) {
        return ResponseEntity.ok(analyticsService.getKPISummary(
                scope, protocolId, siteId, siteAllocationId, investigator, researchScientist, patientId, startDate,
                endDate, status));
    }

    @GetMapping("/trends")
    @Operation(summary = "Get trend data for charts (Admin, CTM, Data Manager, Regulatory Officer only)", description = "Retrieves monthly trend data suitable for Recharts component integration. Restricted to ADMIN, CLINICAL_TRIAL_MANAGER, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<TrendDataDto> getTrendData() {
        return ResponseEntity.ok(analyticsService.getTrendData());
    }

    @PostMapping("/reports")
    @PreAuthorize("hasAnyRole('ADMIN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Generate a new KPI report (Admin, Data Manager, Regulatory Officer only)", description = "Creates a KPI report in the database for the given scope. "
            +
            "Allowed scope formats: 'GLOBAL', " +
            "'PRT-XXXX' (specific Protocol ID), " +
            "'STE-XXXX' (specific Site ID), or " +
            "'ALC-XXXX' (specific Site Allocation ID). " +
            "Restricted to ADMIN, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<KPIReportDto> createReport(
            @RequestParam(name = "scope", required = false) String scope,
            @RequestParam(name = "protocolId", required = false) String protocolId,
            @RequestParam(name = "siteId", required = false) String siteId,
            @RequestParam(name = "siteAllocationId", required = false) String siteAllocationId,
            @RequestParam(name = "allocationId", required = false) String allocationId,
            @RequestParam(name = "investigator", required = false) String investigator,
            @RequestParam(name = "researchScientist", required = false) String researchScientist,
            @RequestParam(name = "patientId", required = false) String patientId,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(name = "status", required = false) String status) {

        String finalSiteAlloc = siteAllocationId != null ? siteAllocationId : allocationId;

        KPIReportDto report = analyticsService.createReport(
                scope, protocolId, siteId, finalSiteAlloc, investigator, researchScientist,
                patientId, startDate, endDate, status);
        return new ResponseEntity<>(report, HttpStatus.CREATED);
    }

    @GetMapping("/reports/{id}")
    @Operation(summary = "Get KPI report by ID (Admin, CTM, Data Manager, Regulatory Officer only)", description = "Retrieves a KPI report by its ID. Restricted to ADMIN, CLINICAL_TRIAL_MANAGER, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<KPIReportDto> getReportById(@PathVariable("id") String id) {
        return ResponseEntity.ok(analyticsService.getReportById(id));
    }

    @GetMapping("/reports")
    @Operation(summary = "Search KPI reports (Admin, CTM, Data Manager, Regulatory Officer only)", description = "Retrieves KPI reports optionally filtered by scope. "
            +
            "Allowed scope formats: 'GLOBAL', 'PRT-XXXX' (Protocol ID), " +
            "'STE-XXXX' (Site ID), or 'ALC-XXXX' (Site Allocation ID). " +
            "Restricted to ADMIN, CLINICAL_TRIAL_MANAGER, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<List<KPIReportDto>> searchReports(
            @RequestParam(name = "scope", required = false) String scope) {
        return ResponseEntity.ok(analyticsService.searchReports(scope));
    }

    @GetMapping(value = "/reports/{id}/export", produces = MediaType.TEXT_PLAIN_VALUE)
    @Operation(summary = "Export KPI report as CSV (Admin, CTM, Data Manager, Regulatory Officer only)", description = "Returns the report metrics formatted as plain CSV text. Restricted to ADMIN, CLINICAL_TRIAL_MANAGER, DATA_MANAGER, and REGULATORY_OFFICER roles.")
    public ResponseEntity<String> exportReport(@PathVariable("id") String id) {
        String csv = analyticsService.exportReportCsv(id);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"kpi_report_" + id + ".csv\"")
                .body(csv);
    }
}
