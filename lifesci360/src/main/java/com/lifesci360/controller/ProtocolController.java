package com.lifesci360.controller;

import com.lifesci360.dto.ProtocolDocumentDto;
import com.lifesci360.constant.ProtocolStatus;
import com.lifesci360.dto.ProtocolDto;
import com.lifesci360.dto.ProtocolStepDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.service.ProtocolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpHeaders;
import com.lifesci360.model.ProtocolDocument;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/protocols")
@Tag(name = "Protocols", description = "Clinical Trial Protocol Management APIs — Protocol lifecycle, workflow steps, and document management")
@Slf4j
public class ProtocolController {
    private final ProtocolService protocolService;

    public ProtocolController(ProtocolService protocolService) {
        this.protocolService = protocolService;
    }

    // ─── Protocol CRUD ─────────────────────────────────────────────────────────

    @PostMapping
    @PreAuthorize("hasRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Create a new clinical protocol", description = "Creates a protocol in ACTIVE status. The protocolId, createdBy, createdAt, and documents fields are server-generated and will be ignored if provided. "
            +
            "Validates that objective, inclusion/exclusion criteria, unique studyCode, and at least one step are provided. "
            +
            "Steps must have unique step numbers within the protocol, and if testRequired is true, testName is required. "
            +
            "Duplicate check detects similar protocols by Title, Phase, Start Date, and End Date, returning 400 unless ignoreDuplicateWarning=true is specified.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Protocol created successfully", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error (duplicate protocol warning, duplicate step numbers, missing testName, or missing ACTIVE status requirements)", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — RESEARCH_SCIENTIST role required", content = @Content)
    })
    public ResponseEntity<ProtocolDto> createProtocol(
            @Valid @RequestBody ProtocolDto protocolDto,
            @Parameter(description = "Bypass duplicate protocol checks if set to true") @RequestParam(required = false, defaultValue = "false") boolean ignoreDuplicateWarning) {
        log.info("Received request to create protocol with studyCode: {}, ignoreDuplicateWarning: {}", protocolDto.getStudyCode(), ignoreDuplicateWarning);
        ProtocolDto created = protocolService.createProtocol(protocolDto, ignoreDuplicateWarning);
        log.info("Protocol created successfully with ID: {}", created.getProtocolId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Search protocols by title, phase, status, and study code", description = "Returns a filtered list of protocols. All parameters are optional — omit to retrieve all accessible protocols.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protocol list returned successfully", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<ProtocolDto>> searchProtocols(
            @Parameter(name = "title", description = "Filter by protocol title (partial match)", example = "Oncology") @RequestParam(value = "title", required = false) String title,
            @Parameter(name = "phase", description = "Filter by clinical phase", example = "PHASE_II", schema = @Schema(allowableValues = {
                    "PHASE_I", "PHASE_II", "PHASE_III", "PHASE_IV",
                    "PRECLINICAL" })) @RequestParam(value = "phase", required = false) String phase,
            @Parameter(name = "status", description = "Filter by protocol status", example = "ACTIVE", schema = @Schema) @RequestParam(value = "status", required = false) ProtocolStatus status,
            @Parameter(name = "studyCode", description = "Filter by study code (partial match)", example = "COVAX26") @RequestParam(value = "studyCode", required = false) String studyCode) {
        log.info("Received request to search protocols with title: {}, phase: {}, status: {}, studyCode: {}", title, phase, status, studyCode);
        List<ProtocolDto> protocols = protocolService.searchProtocols(title, phase, status, studyCode);
        log.info("Successfully fetched matching protocols. Count: {}", protocols.size());
        return ResponseEntity.ok(protocols);
    }

    @GetMapping("/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Retrieve soft-deleted protocols (Admin only)", description = "Returns protocol records that have been soft-deleted. Deleted records are excluded from all normal protocol endpoints.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Deleted protocol list returned successfully", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content)
    })
    public ResponseEntity<List<ProtocolDto>> getDeletedProtocols() {
        log.info("Received request to fetch soft-deleted protocols");
        List<ProtocolDto> protocols = protocolService.getDeletedProtocols();
        log.info("Successfully fetched deleted protocols. Count: {}", protocols.size());
        return ResponseEntity.ok(protocols);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'RESEARCH_SCIENTIST', 'INVESTIGATOR', 'LAB_TECHNICIAN', 'DATA_MANAGER', 'REGULATORY_OFFICER')")
    @Operation(summary = "Get protocol details by ID", description = "Returns the full details of a protocol including its workflow steps and document references.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protocol found and returned", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<ProtocolDto> getProtocolById(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to fetch protocol details for ID: {}", id);
        ProtocolDto protocol = protocolService.getProtocolById(id);
        log.info("Successfully fetched details for protocol ID: {}", id);
        return ResponseEntity.ok(protocol);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Update protocol details", description = "Updates editable fields (title, phase, dates, objective, criteria, steps). Status is immutable via this endpoint. "
            +
            "Enforces unique step numbers, and testName check if testRequired is true.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protocol updated successfully", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error (duplicate step numbers or missing testName)", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<ProtocolDto> updateProtocol(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id,
            @Valid @RequestBody ProtocolDto protocolDto) {
        log.info("Received request to update protocol ID: {}", id);
        ProtocolDto updated = protocolService.updateProtocol(id, protocolDto);
        log.info("Successfully updated protocol ID: {}", id);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Transition protocol workflow status", description = "Enforces the protocol status state machine. "
            +
            "If transitioning to ACTIVE status, validates that objective, inclusion/exclusion criteria, unique studyCode, and at least one step are present in the protocol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protocol status transitioned successfully", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid status transition or validation failure when transitioning to ACTIVE status (missing objective, criteria, unique studyCode, or steps)", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<ProtocolDto> transitionStatus(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id,
            @Parameter(name = "status", description = "Target status to transition to", example = "ACTIVE", schema = @Schema, required = true) @RequestParam(value = "status") ProtocolStatus status) {
        log.info("Received request to transition protocol ID: {} to status: {}", id, status);
        ProtocolDto updated = protocolService.transitionProtocolStatus(id, status);
        log.info("Protocol ID: {} status transitioned successfully to: {}", id, status);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a protocol (Admin only)", description = "Permanently deletes a protocol record. Only SUSPENDED protocols should be deleted.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Protocol deleted successfully — no content returned"),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<Void> deleteProtocol(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to delete protocol ID: {}", id);
        protocolService.deleteProtocol(id);
        log.info("Successfully deleted protocol ID: {}", id);
        return ResponseEntity.noContent().build();
    }

    // ─── Protocol Step Management ───────────────────────────────────────────────

    @PostMapping("/{id}/steps")
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Add a workflow step to a protocol", description = "Appends a new structured step (visit) to the specified protocol. Enforces unique step numbers within the protocol, and testName check if testRequired is true.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Step added successfully", content = @Content(schema = @Schema(implementation = ProtocolStepDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — duplicate step numbers, missing testName, or required fields missing", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<ProtocolStepDto> addStep(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id,
            @Valid @RequestBody ProtocolStepDto stepDto) {
        log.info("Received request to add step number {} to protocol ID: {}", stepDto.getStepNumber(), id);
        ProtocolStepDto created = protocolService.addStep(id, stepDto);
        log.info("Step added successfully with ID: {} to protocol ID: {}", created.getStepId(), id);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}/steps/{stepId}")
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Update a protocol step", description = "Updates the details of an existing step within the specified protocol. Enforces unique step numbers, and testName check if testRequired is true.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Step updated successfully", content = @Content(schema = @Schema(implementation = ProtocolStepDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — duplicate step numbers, missing testName, or invalid payload", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol or step not found", content = @Content)
    })
    public ResponseEntity<ProtocolStepDto> updateStep(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id,
            @Parameter(description = "Step business ID", example = "STEP-0001", required = true) @PathVariable("stepId") String stepId,
            @Valid @RequestBody ProtocolStepDto stepDto) {
        log.info("Received request to update step ID: {} in protocol ID: {}", stepId, id);
        ProtocolStepDto updated = protocolService.updateStep(id, stepId, stepDto);
        log.info("Successfully updated step ID: {} in protocol ID: {}", stepId, id);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}/steps/{stepId}")
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Delete a protocol step (Research Scientist only)", description = "Removes a specific workflow step from the protocol.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Step deleted successfully — no content returned"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — RESEARCH_SCIENTIST role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol or step not found", content = @Content)
    })
    public ResponseEntity<Void> deleteStep(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id,
            @Parameter(description = "Step business ID", example = "STEP-0001", required = true) @PathVariable("stepId") String stepId) {
        log.info("Received request to delete step ID: {} from protocol ID: {}", stepId, id);
        protocolService.deleteStep(id, stepId);
        log.info("Successfully deleted step ID: {} from protocol ID: {}", stepId, id);
        return ResponseEntity.noContent().build();
    }

    // ─── Protocol Document Upload ───────────────────────────────────────────────

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Upload a protocol document (Research Scientist only)", description = "Uploads a PDF file and links it as an official protocol document directly into the database. Provide a version label (e.g., v1.0) and the file via multipart form.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document uploaded successfully", content = @Content(schema = @Schema(implementation = ProtocolDocumentDto.class))),
            @ApiResponse(responseCode = "400", description = "Empty file, invalid type (PDF only), size exceeds 10MB, or duplicate file name", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<ProtocolDocumentDto> uploadDocument(
            @PathVariable("id") String id,
            @RequestParam("version") String version,
            @RequestParam("file") MultipartFile file) {
        log.info("Received request to upload protocol document for ID: {}, version: {}", id, version);

        if (file.isEmpty()) {
            log.warn("uploadDocument failed: Uploaded file is empty.");
            throw new BadRequestException("Failed to upload empty file");
        }

        String originalFileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
        if (originalFileName.contains("..")) {
            log.warn("uploadDocument failed: Filename contains invalid path sequence: {}", originalFileName);
            throw new BadRequestException("Filename contains invalid path sequence " + originalFileName);
        }

        // Validate file type (PDF only)
        String contentType = file.getContentType();
        boolean isPdf = (contentType != null && contentType.equalsIgnoreCase("application/pdf"))
                || originalFileName.toLowerCase().endsWith(".pdf");
        if (!isPdf) {
            log.warn("uploadDocument failed: Only PDF files are allowed. Content type was: {}", contentType);
            throw new BadRequestException("Only PDF files are allowed.");
        }

        // Validate file size (10MB limit)
        if (file.getSize() > 10 * 1024 * 1024) {
            log.warn("uploadDocument failed: File size {} exceeds 10MB limit.", file.getSize());
            throw new BadRequestException("File size exceeds the maximum limit of 10MB");
        }

        // Prevent duplicate uploads of the same file for the same protocol
        List<ProtocolDocumentDto> existingDocs = protocolService.getDocuments(id);
        boolean fileExists = existingDocs.stream()
                .anyMatch(doc -> doc.getFileName().equalsIgnoreCase(originalFileName));
        if (fileExists) {
            log.warn("uploadDocument failed: Document named {} already exists for protocol ID: {}", originalFileName, id);
            throw new BadRequestException(
                    "A document with the name '" + originalFileName + "' has already been uploaded for this protocol.");
        }

        try {
            ProtocolDocumentDto documentDto = protocolService.uploadDocument(id, version, originalFileName,
                    "application/pdf", file.getSize(), file.getBytes());
            log.info("Protocol document uploaded successfully: {} (ID: {})", originalFileName, documentDto.getDocumentId());
            return new ResponseEntity<>(documentDto, HttpStatus.CREATED);
        } catch (IOException ex) {
            log.error("uploadDocument error reading file: {}. Exception: {}", originalFileName, ex.getMessage(), ex);
            throw new BadRequestException("Could not read file " + originalFileName + ". Error: " + ex.getMessage());
        }
    }

    @GetMapping("/{id}/documents/{documentId}/download")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESEARCH_SCIENTIST', 'REGULATORY_OFFICER', 'CLINICAL_TRIAL_MANAGER', 'INVESTIGATOR')")
    @Operation(summary = "Download a protocol document PDF by ID", description = "Retrieves the PDF document from the database and returns it with filename and Content-Type headers preserved.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document downloaded successfully", content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400", description = "Invalid download request", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Document not found", content = @Content)
    })
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable("id") String id,
            @PathVariable("documentId") String documentId) {
        log.info("Received request to download document ID: {} for protocol ID: {}", documentId, id);

        ProtocolDocument doc = protocolService.getDocumentById(documentId);
        if (!doc.getProtocol().getProtocolId().equals(id)) {
            log.warn("downloadDocument failed: Document ID {} does not belong to protocol ID {}", documentId, id);
            throw new BadRequestException("Document ID " + documentId + " does not belong to protocol ID " + id);
        }

        log.info("Successfully fetched document data for download. Filename: {}", doc.getFileName());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFileName() + "\"")
                .body(doc.getDocumentData());
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    @PreAuthorize("hasAnyRole('RESEARCH_SCIENTIST')")
    @Operation(summary = "Delete a protocol document by ID", description = "Removes the protocol document directly from the database.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Document deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Document not found", content = @Content)
    })
    public ResponseEntity<Void> deleteDocument(
            @PathVariable("id") String id,
            @PathVariable("documentId") String documentId) {
        log.info("Received request to delete document ID: {} from protocol ID: {}", documentId, id);
        protocolService.deleteDocument(id, documentId);
        log.info("Successfully deleted document ID: {} from protocol ID: {}", documentId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESEARCH_SCIENTIST', 'REGULATORY_OFFICER')")
    @Operation(summary = "List protocol documents (Admin, Research Scientist, Regulatory Officer)", description = "Returns all document metadata entries linked to the specified protocol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document list returned successfully", content = @Content(schema = @Schema(implementation = ProtocolDocumentDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol not found", content = @Content)
    })
    public ResponseEntity<List<ProtocolDocumentDto>> getDocuments(
            @Parameter(description = "Protocol business ID", example = "PROT-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to list documents for protocol ID: {}", id);
        List<ProtocolDocumentDto> documents = protocolService.getDocuments(id);
        log.info("Successfully fetched documents list for protocol ID: {}. Count: {}", id, documents.size());
        return ResponseEntity.ok(documents);
    }

    @PostMapping("/{id}/sites/{allocationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER')")
    @Operation(summary = "Assign a site to a protocol (Admin, CTM)", description = "Associates the specified clinical site (via allocation ID) with the protocol. Only ACTIVE sites can be assigned; assigning an INACTIVE site will return a validation error.Both the protocol and the clinical site must be in ACTIVE status to successfully complete this assignment.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Site assigned to protocol successfully", content = @Content(schema = @Schema(implementation = ProtocolDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — site is INACTIVE, or site allocation is already assigned to this protocol", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin or Clinical Trial Manager role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Protocol or Site Allocation not found", content = @Content)
    })
    public ResponseEntity<ProtocolDto> assignSite(
            @PathVariable("id") String protocolId,
            @PathVariable("allocationId") String allocationId) {
        log.info("Received request to assign site allocation ID: {} to protocol ID: {}", allocationId, protocolId);
        ProtocolDto updated = protocolService.assignSite(protocolId, allocationId);
        log.info("Successfully assigned site allocation ID: {} to protocol ID: {}", allocationId, protocolId);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}/sites/{allocationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER')")
    @Operation(summary = "Unassign a site from a protocol (Admin, CTM)", description = "Removes the association between the specified clinical site and the protocol.")
    public ResponseEntity<ProtocolDto> unassignSite(
            @PathVariable("id") String protocolId,
            @PathVariable("allocationId") String allocationId) {
        log.info("Received request to unassign site allocation ID: {} from protocol ID: {}", allocationId, protocolId);
        ProtocolDto updated = protocolService.unassignSite(protocolId, allocationId);
        log.info("Successfully unassigned site allocation ID: {} from protocol ID: {}", allocationId, protocolId);
        return ResponseEntity.ok(updated);
    }
}
