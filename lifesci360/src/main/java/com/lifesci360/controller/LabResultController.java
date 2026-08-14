package com.lifesci360.controller;

import com.lifesci360.dto.LabResultDto;
import com.lifesci360.constant.LabResultStatus;
import com.lifesci360.service.LabResultService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/lab-results")
@Tag(name = "Lab Results", description = "Laboratory Result Recording & Workflow APIs — Record, review, approve, and track lab results")
@Slf4j
public class LabResultController {

    private final LabResultService labResultService;

    public LabResultController(LabResultService labResultService) {
        this.labResultService = labResultService;
    }
    @PostMapping
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN')")
    @Operation(
        summary = "Record a new laboratory test result (Lab Tech)",
        description = "Creates a new lab result record linked to a sample. The resultId is auto-generated (e.g., RES-0001). " +
            "resultDate is always server-set to the current date/time and cannot be supplied by the client. " +
            "New results are created in PENDING status and must be reviewed before being marked APPROVED."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Lab result recorded successfully",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "400", description = "Validation error — sample ID, test type, or result value missing, or the test type has already been recorded for this sample", content = @Content),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — LAB_TECHNICIAN role required", content = @Content)
    })
    public ResponseEntity<LabResultDto> addResult(@Valid @RequestBody LabResultDto dto) {
        log.info("Received request to record new lab result for sample ID: {}", dto.getSampleId());
        LabResultDto created = labResultService.addResult(dto);
        log.info("Lab result recorded successfully with ID: {} for sample: {}", created.getResultId(), created.getSampleId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get lab result by ID",
        description = "Returns the full details of a specific laboratory result record."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lab result found and returned",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
        @ApiResponse(responseCode = "404", description = "Lab result not found", content = @Content)
    })
    public ResponseEntity<LabResultDto> getResultById(
            @Parameter(description = "Lab result business ID", example = "RES-0001", required = true)
            @PathVariable("id") String id) {
        log.info("Received request to fetch lab result details for ID: {}", id);
        LabResultDto result = labResultService.getResultById(id);
        log.info("Lab result details successfully fetched for ID: {}", id);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/sample/{sampleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get all lab results for a specific sample",
        description = "Returns all laboratory test results associated with the given sample."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Sample lab results returned",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
        @ApiResponse(responseCode = "404", description = "Sample not found", content = @Content)
    })
    public ResponseEntity<List<LabResultDto>> getResultsBySample(
            @Parameter(description = "Sample business ID", example = "SAMP-0001", required = true)
            @PathVariable("sampleId") String sampleId) {
        log.info("Received request to fetch lab results for sample ID: {}", sampleId);
        List<LabResultDto> results = labResultService.getResultsBySample(sampleId);
        log.info("Lab results retrieved successfully for sample ID: {}. Count: {}", sampleId, results.size());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get all lab results filtered by workflow status",
        description = "Returns all lab results that currently have the specified review status."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Filtered lab results returned",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<LabResultDto>> getResultsByStatus(
            @Parameter(description = "Review status to filter by", example = "PENDING",
                schema = @Schema,
                required = true)
            @PathVariable("status") LabResultStatus status) {
        log.info("Received request to search lab results with status: {}", status);
        List<LabResultDto> results = labResultService.getResultsByStatus(status);
        log.info("Lab results search completed. Count: {}", results.size());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/protocol/{protocolId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get lab results by protocol (role-scoped)",
        description = "Returns all lab results whose sample belongs to the given protocol. " +
            "ADMIN and oversight roles see all; an INVESTIGATOR may only access protocols allocated to them; " +
            "a LAB_TECHNICIAN sees only results for samples belonging to their assigned site."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Protocol lab results returned (scoped to the caller's role)",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role or protocol not assigned to the investigator", content = @Content),
        @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<List<LabResultDto>> getResultsByProtocol(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true)
            @PathVariable("protocolId") String protocolId) {
        log.info("Received request to fetch lab results for protocol ID: {}", protocolId);
        List<LabResultDto> results = labResultService.getResultsByProtocol(protocolId);
        log.info("Lab results retrieved successfully for protocol ID: {}. Count: {}", protocolId, results.size());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/investigator/{investigator}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get lab results by investigator (role-scoped)",
        description = "Returns all lab results for protocols allocated to the given investigator (by username or user ID). " +
            "ADMIN and oversight roles see all; an INVESTIGATOR may only query their own results; " +
            "a LAB_TECHNICIAN sees only results for samples belonging to their assigned site."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Investigator lab results returned (scoped to the caller's role)",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — an investigator may only query their own results, or a lab technician is not authorized to access results for this investigator", content = @Content),
        @ApiResponse(responseCode = "404", description = "Investigator not found", content = @Content)
    })
    public ResponseEntity<List<LabResultDto>> getResultsByInvestigator(
            @Parameter(description = "Investigator username or user ID", example = "INV-0001", required = true)
            @PathVariable("investigator") String investigator) {
        log.info("Received request to fetch lab results for investigator: {}", investigator);
        List<LabResultDto> results = labResultService.getResultsByInvestigator(investigator);
        log.info("Lab results retrieved successfully for investigator: {}. Count: {}", investigator, results.size());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/site/{siteId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get lab results by site (role-scoped)",
        description = "Returns all lab results for samples collected at the given site. " +
            "ADMIN and oversight roles see all; an INVESTIGATOR or LAB_TECHNICIAN may only query a site they belong to (their own assigned site) — otherwise 403 — " +
            "and an investigator's results are still limited to patients they are authorized for."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Site lab results returned (scoped to the caller's role)",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
        @ApiResponse(responseCode = "404", description = "Site not found", content = @Content)
    })
    public ResponseEntity<List<LabResultDto>> getResultsBySite(
            @Parameter(description = "Site business ID", example = "STE-0001", required = true)
            @PathVariable("siteId") String siteId) {
        log.info("Received request to fetch lab results for site ID: {}", siteId);
        List<LabResultDto> results = labResultService.getResultsBySite(siteId);
        log.info("Lab results retrieved successfully for site ID: {}. Count: {}", siteId, results.size());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Get lab results by patient (role-scoped)",
        description = "Returns all lab results for samples belonging to the given patient. " +
            "ADMIN and oversight roles see all; an INVESTIGATOR may only access a patient they enrolled, or a patient of a colleague who shares the same protocol AND same site (otherwise 403); " +
            "a LAB_TECHNICIAN sees only results for samples belonging to their assigned site."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Patient lab results returned (scoped to the caller's role)",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
        @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content)
    })
    public ResponseEntity<List<LabResultDto>> getResultsByPatient(
            @Parameter(description = "Patient business ID", example = "SUBJ-0001", required = true)
            @PathVariable("patientId") String patientId) {
        log.info("Received request to fetch lab results for patient ID: {}", patientId);
        List<LabResultDto> results = labResultService.getResultsByPatient(patientId);
        log.info("Lab results retrieved successfully for patient ID: {}. Count: {}", patientId, results.size());
        return ResponseEntity.ok(results);
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(
        summary = "Review, approve, or reject a lab result (Research Scientist)",
        description = "Transitions a lab result to APPROVED or REJECTED after clinical review. Restricted strictly to the RESEARCH_SCIENTIST who created the protocol."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lab result review status updated",
            content = @Content(schema = @Schema(implementation = LabResultDto.class))),
        @ApiResponse(responseCode = "400", description = "Invalid review status", content = @Content),
        @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — Only the RESEARCH_SCIENTIST who created the protocol can review its results", content = @Content),
        @ApiResponse(responseCode = "404", description = "Lab result not found", content = @Content)
    })
    public ResponseEntity<LabResultDto> reviewResult(
            @Parameter(description = "Lab result business ID", example = "RES-0001", required = true)
            @PathVariable("id") String id,
            @Parameter(description = "Review decision — APPROVED or REJECTED", example = "APPROVED",
                schema = @Schema,
                required = true)
            @RequestParam("status") LabResultStatus status,
            @Parameter(description = "Optional clinical remarks or reason for rejection", example = "Values within expected normal range for Phase II trial cohort")
            @RequestParam(value = "remarks", required = false) String remarks,
            @Parameter(description = "Optional severity update", example = "NORMAL")
            @RequestParam(value = "severity", required = false) com.lifesci360.constant.Severity severity) {
        log.info("Received request to review lab result ID: {} with status: {}", id, status);
        LabResultDto reviewed = labResultService.reviewResult(id, status, remarks, severity);
        log.info("Lab result ID: {} reviewed successfully. Status: {}", id, reviewed.getStatus());
        return ResponseEntity.ok(reviewed);
    }
}