package com.lifesci360.controller;

import com.lifesci360.dto.AuditLogDto;
import com.lifesci360.dto.ComplianceDashboardDto;
import com.lifesci360.dto.ComplianceReportDto;
import com.lifesci360.dto.ReportRequestDto;
import com.lifesci360.service.ComplianceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/compliance")
@Tag(name = "Compliance & Audit Management", description = "Compliance dashboard, Audit Log filtering, and Regulatory reporting APIs")
@Slf4j
public class ComplianceController {

        private final ComplianceService complianceService;

        public ComplianceController(ComplianceService complianceService) {
                this.complianceService = complianceService;
        }

        @GetMapping("/dashboard")
        @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER', 'CLINICAL_TRIAL_MANAGER')")
        @Operation(summary = "Get compliance dashboard metrics (Admin, Regulatory Officer, CTM only)", description = "Retrieves overall compliance scores, protocol adherence rates, and count details. Restricted to ADMIN, REGULATORY_OFFICER, and CLINICAL_TRIAL_MANAGER roles.")
        public ResponseEntity<ComplianceDashboardDto> getDashboard(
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
                return ResponseEntity.ok(complianceService.getComplianceDashboard(
                                scope, protocolId, siteId, siteAllocationId, investigator, researchScientist, patientId,
                                startDate, endDate, status));
        }

        @GetMapping("/audit-logs")
        @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER')")
        @Operation(summary = "Search and filter audit logs (Admin, Regulatory Officer only)", description = "Allows filtering logs by user, role, module, action type, and date range, with database-level pagination. Restricted to ADMIN and REGULATORY_OFFICER roles.")
        public ResponseEntity<Page<AuditLogDto>> getAuditLogs(
                        @RequestParam(name = "user", required = false) String user,
                        @RequestParam(name = "role", required = false) String role,
                        @RequestParam(name = "module", required = false) String module,
                        @RequestParam(name = "actionType", required = false) String actionType,
                        @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
                        @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
                        @Parameter(description = "Zero-based page index", example = "0") @RequestParam(name = "page", defaultValue = "0") int page,
                        @Parameter(description = "Page size", example = "20") @RequestParam(name = "size", defaultValue = "20") int size) {
                Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "performedAt"));
                return ResponseEntity.ok(
                                complianceService.searchAuditLogs(user, role, module, actionType, startDate, endDate, pageable));
        }

        @PostMapping("/reports")
        @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER')")
        @Operation(summary = "Generate a new compliance report (Admin, Regulatory Officer only)", description = "Creates a compliance report record in the database for the given scope. "
                        +
                        "Allowed scope formats: 'GLOBAL' (overall dashboard), " +
                        "'PRT-XXXX' (specific Protocol ID), " +
                        "'STE-XXXX' (specific Site ID), or " +
                        "'ALC-XXXX' (specific Site Allocation ID). " +
                        "Restricted to ADMIN and REGULATORY_OFFICER roles.")
        public ResponseEntity<ComplianceReportDto> createReport(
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

                ComplianceReportDto report = complianceService.createReport(
                                scope, protocolId, siteId, finalSiteAlloc, investigator, researchScientist, patientId,
                                startDate, endDate, status);
                return new ResponseEntity<>(report, HttpStatus.CREATED);
        }

        @GetMapping("/reports/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER', 'CLINICAL_TRIAL_MANAGER')")
        @Operation(summary = "Get compliance report by ID (Admin, Regulatory Officer, CTM only)", description = "Retrieves a compliance report by its ID. Restricted to ADMIN, REGULATORY_OFFICER, and CLINICAL_TRIAL_MANAGER roles.")
        public ResponseEntity<ComplianceReportDto> getReportById(@PathVariable("id") String id) {
                return ResponseEntity.ok(complianceService.getReportById(id));
        }

        @GetMapping("/reports")
        @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER', 'CLINICAL_TRIAL_MANAGER')")
        @Operation(summary = "Search compliance reports (Admin, Regulatory Officer, CTM only)", description = "Retrieves compliance reports optionally filtered by scope. "
                        +
                        "Allowed scope formats: 'GLOBAL', 'PRT-XXXX' (Protocol ID), " +
                        "'STE-XXXX' (Site ID), or 'ALC-XXXX' (Site Allocation ID). " +
                        "Restricted to ADMIN, REGULATORY_OFFICER, and CLINICAL_TRIAL_MANAGER roles.")
        public ResponseEntity<List<ComplianceReportDto>> searchReports(
                        @RequestParam(name = "scope", required = false) String scope) {
                return ResponseEntity.ok(complianceService.searchReports(scope));
        }

        @GetMapping(value = "/reports/{id}/export", produces = MediaType.TEXT_PLAIN_VALUE)
        @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER')")
        @Operation(summary = "Export compliance report as CSV (Admin, Regulatory Officer only)", description = "Returns the report metrics formatted as plain CSV text. Restricted to ADMIN and REGULATORY_OFFICER roles.")
        public ResponseEntity<String> exportReport(@PathVariable("id") String id) {
                String csv = complianceService.exportReportCsv(id);
                return ResponseEntity.ok()
                                .header("Content-Disposition",
                                                "attachment; filename=\"compliance_report_" + id + ".csv\"")
                                .body(csv);
        }
}
