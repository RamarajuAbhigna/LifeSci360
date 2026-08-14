package com.lifesci360.controller;

import com.lifesci360.dto.PatientDto;
import com.lifesci360.constant.PatientStatus;
import jakarta.validation.Valid;
import com.lifesci360.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import lombok.extern.slf4j.Slf4j;


@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patients", description = "Clinical Trial Patient Management APIs — Patient registration, enrollment status, and protocol assignment")
@Slf4j
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Register or pre-enroll a new patient (Investigator)", description = "Creates a new patient record. The patientId is auto-generated (e.g., SUBJ-0001). Protocol assignment is optional at registration.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Patient registered successfully", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — name, DOB, gender, or phone missing", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin, CTM, or Investigator role required", content = @Content)
    })
    public ResponseEntity<PatientDto> registerPatient(@Valid @RequestBody PatientDto patientDto) {
        log.info("Received request to register new patient: {}", patientDto.getName());
        PatientDto created = patientService.registerPatient(patientDto);
        log.info("Patient registered successfully with ID: {}", created.getPatientId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }



    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'INVESTIGATOR', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get patient details by ID", description = "Returns full patient profile including enrollment status and assigned protocol. "
            + "An INVESTIGATOR may only retrieve a patient they enrolled, or a patient of a colleague who shares the same protocol AND same site; otherwise 403. "
            + "A REGULATORY_OFFICER receives a masked response — all PII fields (name, phone, DOB, contact) are replaced with 'MASKED' by the service layer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient found and returned", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content)
    })
    public ResponseEntity<PatientDto> getPatientById(
            @Parameter(description = "Patient business ID", example = "SUBJ-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to fetch patient by ID: {}", id);
        PatientDto result = patientService.getPatientById(id);
        log.info("Patient details fetched successfully for ID: {}", id);
        return ResponseEntity.ok(result);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get full patient registry list", description = "Returns all patient records in the system. Access limited to Admin, CTM, Data Manager, and Regulatory Officer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient list returned successfully", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<PatientDto>> getAllPatients() {
        log.info("Received request to fetch full patient registry list.");
        List<PatientDto> list = patientService.getAllPatients();
        log.info("Full patient registry list retrieved successfully. Count: {}", list.size());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER','INVESTIGATOR')")
    @Operation(summary = "Search patients by name or enrollment status", description = "Returns a filtered list of patients. Both parameters are optional. "
            + "For an INVESTIGATOR the results are automatically scoped to patients they enrolled plus patients of colleagues sharing the same protocol AND same site.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search results returned", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<PatientDto>> searchPatients(
            @Parameter(description = "Partial name to search for", example = "Jane") @RequestParam(value = "name", required = false) String name,
            @Parameter(description = "Enrollment status filter", example = "ENROLLED", schema = @Schema) @RequestParam(value = "status", required = false) PatientStatus status) {
        log.info("Received request to search patients with name: {} and status: {}", name, status);
        List<PatientDto> list = patientService.searchPatients(name, status);
        log.info("Patient search completed. Result count: {}", list.size());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/protocol/{protocolId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'RESEARCH_SCIENTIST')")
    @Operation(summary = "Get all patients enrolled in a protocol", description = "Returns a list of all patients assigned to the specified clinical protocol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient cohort returned", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<List<PatientDto>> getPatientsByProtocol(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("protocolId") String protocolId) {
        log.info("Received request to fetch patients by protocol ID: {}", protocolId);
        List<PatientDto> list = patientService.getPatientsByProtocol(protocolId);
        log.info("Patients by protocol retrieved successfully. Count: {}", list.size());
        return ResponseEntity.ok(list);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Update patient profile details (Investigator)", description = "Updates the patient's name, contact info, phone number, and other modifiable fields. "
            + "An INVESTIGATOR may only update a patient they enrolled, or a patient of a colleague sharing the same protocol AND same site; otherwise 403.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient updated successfully", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content)
    })
    public ResponseEntity<PatientDto> updatePatient(
            @Parameter(description = "Patient business ID", example = "SUBJ-0001", required = true) @PathVariable("id") String id,
            @Valid @RequestBody PatientDto patientDto) {
        log.info("Received request to update patient profile for ID: {}", id);
        PatientDto updated = patientService.updatePatient(id, patientDto);
        log.info("Patient profile successfully updated for ID: {}", id);
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Transition patient enrollment status (Investigator)", description = "Updates the patient's enrollment status workflow. Allowed transitions depend on current status. "
            + "An INVESTIGATOR may only act on a patient they enrolled, or a patient of a colleague sharing the same protocol AND same site; otherwise 403.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrollment status updated", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid status transition", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content)
    })
    public ResponseEntity<PatientDto> updateEnrollmentStatus(
            @Parameter(description = "Patient business ID", example = "SUBJ-0001", required = true) @PathVariable("id") String id,
            @Parameter(description = "Target enrollment status", example = "ENROLLED", schema = @Schema, required = true) @RequestParam("status") PatientStatus status) {
        log.info("Received request to update enrollment status for patient ID: {} to: {}", id, status);
        PatientDto updated = patientService.updateEnrollmentStatus(id, status);
        log.info("Enrollment status successfully updated for patient ID: {} to: {}", id, status);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/investigator/{investigatorId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR')")
    @Operation(
            summary = "Get all patients managed by an investigator (Admin, CTM, Data Manager, Research Scientist, Investigator)",
            description = "Returns a list of all patients assigned to protocols that are managed by the given investigator ID. Investigators can only view their own patients."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patients retrieved successfully", content = @Content(schema = @Schema(implementation = PatientDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - invalid JWT token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions or not viewing your own patients", content = @Content),
            @ApiResponse(responseCode = "404", description = "Investigator not found", content = @Content)
    })
    public ResponseEntity<List<PatientDto>> getPatientsByInvestigator(
            @Parameter(description = "Investigator User ID", example = "INV-0001", required = true)
            @PathVariable("investigatorId") String investigatorId) {
        log.info("Received request to get patients by investigator ID: {}", investigatorId);
        List<PatientDto> list = patientService.getPatientsByInvestigator(investigatorId);
        log.info("Patients by investigator retrieved successfully. Count: {}", list.size());
        return ResponseEntity.ok(list);
    }


}