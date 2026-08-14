package com.lifesci360.controller;

import com.lifesci360.dto.SampleDto;
import com.lifesci360.constant.SampleStatus;
import com.lifesci360.service.SampleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/samples")
@Tag(name = "Samples", description = "Sample & Biospecimen Management APIs — Registration, tracking, and status management of biological samples")
@Slf4j
public class SampleController {

    private final SampleService sampleService;

    public SampleController(SampleService sampleService) {
        this.sampleService = sampleService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INVESTIGATOR')")
    @Operation(summary = "Register a new clinical sample (Investigator)", description = "Creates a new biospecimen sample record. The sampleId is auto-generated (e.g., SAMP-0001). "
            + "Only an Investigator assigned to the Patient, Protocol, and Site is allowed to create samples. "
            + "The status is automatically assigned as REQUESTED. The collectedBy and collectedDate fields must not be provided during registration.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Sample registered successfully", content = @Content(schema = @Schema(implementation = SampleDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — protocol ID, patient ID missing/invalid, or collection date present during creation", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — INVESTIGATOR role required", content = @Content)
    })
    public ResponseEntity<SampleDto> registerSample(@Valid @RequestBody SampleDto sampleDto) {
        log.info("Received request to register sample for patient ID: {} under protocol: {}", sampleDto.getPatientId(), sampleDto.getProtocolId());
        SampleDto created = sampleService.registerSample(sampleDto);
        log.info("Sample registered successfully with ID: {}", created.getSampleId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get sample details by ID", description = "Returns the full details of a specific sample record. "
            + "An INVESTIGATOR may only access samples of patients they are authorized for (own or same-protocol-same-site); a LAB_TECHNICIAN only samples of their assigned site.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sample found and returned", content = @Content(schema = @Schema(implementation = SampleDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Sample not found", content = @Content)
    })
    public ResponseEntity<SampleDto> getSampleById(
            @Parameter(description = "Sample business ID", example = "SAMP-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to fetch sample details for ID: {}", id);
        SampleDto sample = sampleService.getSampleById(id);
        log.info("Sample details successfully fetched for ID: {}", id);
        return ResponseEntity.ok(sample);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Search samples by type and status (role-scoped)", description = "Returns a filtered list of samples. Both parameters are optional — omit to retrieve all samples. "
            +
            "Results are automatically scoped to the caller's role: ADMIN, CLINICAL_TRIAL_MANAGER, RESEARCH_SCIENTIST, DATA_MANAGER and REGULATORY_OFFICER see all matching samples; "
            +
            "INVESTIGATOR sees only samples of patients they enrolled, plus patients of colleagues who share the same protocol AND same site; "
            +
            "LAB_TECHNICIAN sees only samples belonging to their assigned site.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sample list returned (scoped to the caller's role)", content = @Content(schema = @Schema(implementation = SampleDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<SampleDto>> searchSamples(
            @Parameter(description = "Sample type filter", example = "BLOOD", schema = @Schema(allowableValues = {
                    "BLOOD", "URINE", "TISSUE", "SALIVA", "CSF", "PLASMA", "SERUM",
                    "OTHER" })) @RequestParam(value = "sampleType", required = false) String sampleType,
            @Parameter(description = "Processing status filter", example = "COLLECTED", schema = @Schema) @RequestParam(value = "status", required = false) SampleStatus status) {
        log.info("Received request to search samples with type: {} and status: {}", sampleType, status);
        List<SampleDto> samples = sampleService.searchSamples(sampleType, status);
        log.info("Sample search completed. Count: {}", samples.size());
        return ResponseEntity.ok(samples);
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get all samples for a specific patient", description = "Returns all biospecimen samples collected from the specified patient. "
            + "An INVESTIGATOR may only access a patient they enrolled, or a patient of a colleague sharing the same protocol AND same site (otherwise 403); a LAB_TECHNICIAN is scoped to their assigned site.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient samples returned", content = @Content(schema = @Schema(implementation = SampleDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Patient not found", content = @Content)
    })
    public ResponseEntity<List<SampleDto>> getSamplesByPatient(
            @Parameter(description = "Patient business ID", example = "SUBJ-0001", required = true) @PathVariable("patientId") String patientId) {
        log.info("Received request to fetch samples for patient ID: {}", patientId);
        List<SampleDto> samples = sampleService.getSamplesByPatient(patientId);
        log.info("Samples retrieved successfully for patient ID: {}. Count: {}", patientId, samples.size());
        return ResponseEntity.ok(samples);
    }

    @GetMapping("/protocol/{protocolId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get all samples linked to a protocol", description = "Returns all samples collected under the specified clinical protocol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protocol samples returned", content = @Content(schema = @Schema(implementation = SampleDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<List<SampleDto>> getSamplesByProtocol(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("protocolId") String protocolId) {
        log.info("Received request to fetch samples for protocol ID: {}", protocolId);
        List<SampleDto> samples = sampleService.getSamplesByProtocol(protocolId);
        log.info("Samples retrieved successfully for protocol ID: {}. Count: {}", protocolId, samples.size());
        return ResponseEntity.ok(samples);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN')")
    @Operation(summary = "Update sample processing status (Lab Tech only)", description = "Transitions the sample to a new processing status. Only Lab Technicians assigned to the sample's site may update sample status. The sample collection date and collector are automatically set when transitioning to COLLECTED.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sample status updated successfully", content = @Content(schema = @Schema(implementation = SampleDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid status value or invalid status transition", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — LAB_TECHNICIAN role required; the technician must be assigned to the sample's site", content = @Content),
            @ApiResponse(responseCode = "404", description = "Sample not found", content = @Content)
    })
    public ResponseEntity<SampleDto> updateStatus(
            @Parameter(description = "Sample business ID", example = "SAMP-0001", required = true) @PathVariable("id") String id,
            @Parameter(description = "New processing status", example = "PROCESSING", schema = @Schema, required = true) @RequestParam("status") SampleStatus status) {
        log.info("Received request to update status of sample ID: {} to: {}", id, status);
        SampleDto updated = sampleService.updateStatus(id, status);
        log.info("Sample status successfully updated for sample ID: {} to: {}", id, status);
        return ResponseEntity.ok(updated);
    }
}
