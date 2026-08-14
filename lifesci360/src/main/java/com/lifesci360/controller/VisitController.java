package com.lifesci360.controller;

import com.lifesci360.dto.VisitDto;
import com.lifesci360.constant.VisitStatus;
import com.lifesci360.service.VisitService;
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
@RequestMapping("/api/visits")
@Tag(name = "Visits", description = "Visit Scheduling & Attendance Tracking APIs — Schedule, update, and record patient visit attendance")
@Slf4j
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }
    @PostMapping
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Schedule a patient visit (Investigator)", description = "Creates a new visit record for a patient. The visitId is auto-generated (e.g., VIS-0001). "
            + "An INVESTIGATOR may only schedule visits for a patient they enrolled, or a patient of a colleague sharing the same protocol AND same site; otherwise 403.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Visit scheduled successfully", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — patient ID, visit name, or date missing", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — CTM or Admin role required", content = @Content)
    })
    public ResponseEntity<VisitDto> scheduleVisit(@Valid @RequestBody VisitDto dto) {
        log.info("Received request to schedule new visit for patient: {}", dto.getPatientId());
        VisitDto created = visitService.scheduleVisit(dto);
        log.info("Visit scheduled successfully with ID: {}", created.getVisitId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Retrieve soft-deleted visits (Admin only)", description = "Returns visit records that have been soft-deleted. Deleted records are excluded from all normal visit endpoints.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Deleted visit list returned successfully", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content)
    })
    public ResponseEntity<List<VisitDto>> getDeletedVisits() {
        log.info("Received request to fetch soft-deleted visits");
        List<VisitDto> visits = visitService.getDeletedVisits();
        log.info("Successfully fetched deleted visits. Count: {}", visits.size());
        return ResponseEntity.ok(visits);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get visit details by ID", description = "Returns the details of a specific visit by its business ID. "
            + "An INVESTIGATOR may only view visits of patients they are authorized for (own or same-protocol-same-site); a LAB_TECHNICIAN only for patients of their assigned site.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visit found and returned", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Visit not found", content = @Content)
    })
    public ResponseEntity<VisitDto> getVisitById(
            @Parameter(description = "Visit business ID", example = "VIS-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to fetch details for visit: {}", id);
        VisitDto visit = visitService.getVisitById(id);
        log.info("Successfully fetched details for visit: {}", id);
        return ResponseEntity.ok(visit);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get all visits in the system", description = "Returns a complete list of all visit records.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visit list returned", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<VisitDto>> getAllVisits() {
        log.info("Received request to fetch all visits");
        List<VisitDto> visits = visitService.getAllVisits();
        log.info("Successfully fetched all visits. Count: {}", visits.size());
        return ResponseEntity.ok(visits);
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get all visits for a specific patient", description = "Returns all scheduled and completed visits for the specified patient. "
            + "An INVESTIGATOR may only access a patient they enrolled, or a patient of a colleague sharing the same protocol AND same site; otherwise 403.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient visits returned", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content)
    })
    public ResponseEntity<List<VisitDto>> getVisitsByPatient(
            @Parameter(description = "Patient business ID", example = "SUBJ-0001", required = true) @PathVariable("patientId") String patientId) {
        log.info("Received request to fetch visits for patient: {}", patientId);
        List<VisitDto> visits = visitService.getVisitsByPatient(patientId);
        log.info("Successfully fetched visits for patient: {}. Count: {}", patientId, visits.size());
        return ResponseEntity.ok(visits);
    }

    @GetMapping("/protocol/{protocolId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get all visits associated with a protocol", description = "Returns all visits linked to the specified clinical protocol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protocol visits returned", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<List<VisitDto>> getVisitsByProtocol(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("protocolId") String protocolId) {
        log.info("Received request to fetch visits for protocol: {}", protocolId);
        List<VisitDto> visits = visitService.getVisitsByProtocol(protocolId);
        log.info("Successfully fetched visits for protocol: {}. Count: {}", protocolId, visits.size());
        return ResponseEntity.ok(visits);
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get all visits filtered by status", description = "Returns all visits matching the given status value.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Filtered visits returned", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<VisitDto>> getVisitsByStatus(
            @Parameter(description = "Visit status to filter by", example = "SCHEDULED", schema = @Schema, required = true) @PathVariable("status") VisitStatus status) {
        log.info("Received request to fetch visits with status: {}", status);
        List<VisitDto> visits = visitService.getVisitsByStatus(status);
        log.info("Successfully fetched visits with status: {}. Count: {}", status, visits.size());
        return ResponseEntity.ok(visits);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Update visit configuration or dates (Investigator)", description = "Updates the visit name, date, protocol assignment, and other editable fields. "
            + "An INVESTIGATOR may only update visits of patients they are authorized for (own or same-protocol-same-site); otherwise 403.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visit updated successfully", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — CTM or Admin role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Visit not found", content = @Content)
    })
    public ResponseEntity<VisitDto> updateVisit(
            @Parameter(description = "Visit business ID", example = "VIS-0001", required = true) @PathVariable("id") String id,
            @Valid @RequestBody VisitDto dto) {
        log.info("Received request to update visit ID: {}", id);
        VisitDto updated = visitService.updateVisit(id, dto);
        log.info("Successfully updated visit ID: {}", id);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Record visit attendance or update status (Investigator)", description = "Updates the visit status to record attendance, completion, or cancellation. Optional notes and date can be added. "
            + "An INVESTIGATOR may only act on visits of patients they are authorized for (own or same-protocol-same-site); otherwise 403.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visit status updated", content = @Content(schema = @Schema(implementation = VisitDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid status value or missing reschedule date", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — CTM, Admin, or Investigator required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Visit not found", content = @Content)
    })
    public ResponseEntity<VisitDto> updateVisitStatus(
            @Parameter(description = "Visit business ID", example = "VIS-0001", required = true) @PathVariable("id") String id,
            @Parameter(description = "New visit status", example = "COMPLETED", schema = @Schema, required = true) @RequestParam("status") VisitStatus status,
            @Parameter(description = "Optional clinical notes for this status update", example = "Patient completed all assessments without adverse events") @RequestParam(value = "notes", required = false) String notes,
            @Parameter(description = "New scheduled date if status is RESCHEDULED", example = "2026-07-25") @RequestParam(value = "date", required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate date) {
        log.info("Received request to update status of visit ID: {} to status: {}", id, status);
        VisitDto updated = visitService.updateVisitStatus(id, status, notes, date);
        log.info("Successfully updated status of visit ID: {} to status: {}", id, status);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CLINICAL_TRIAL_MANAGER')")
    @Operation(summary = "Delete a visit record (Admin, CTM)", description = "Permanently removes the visit record. Use with caution — this cannot be undone.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Visit deleted successfully — no content returned"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin or Clinical Trial Manager role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Visit not found", content = @Content)
    })
    public ResponseEntity<Void> deleteVisit(
            @Parameter(description = "Visit business ID", example = "VIS-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to delete visit ID: {}", id);
        visitService.deleteVisit(id);
        log.info("Successfully deleted visit ID: {}", id);
        return ResponseEntity.noContent().build();
    }
}
