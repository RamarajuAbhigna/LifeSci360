package com.lifesci360.controller;

import com.lifesci360.dto.SiteDto;
import com.lifesci360.dto.SiteAllocationDto;
import com.lifesci360.service.SiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sites")
@Tag(name = "Sites", description = "Clinical Trial Site Configuration APIs — Site setup, protocol assignment, and investigator assignment")
@Slf4j
public class SiteController {

    private final SiteService siteService;

    public SiteController(SiteService siteService) {
        this.siteService = siteService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new clinical trial site (Admin only)", description = "Registers a new clinical site. The siteId is auto-generated (e.g., SITE-0001). Protocol and investigator assignments are optional at creation.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Site created successfully", content = @Content(schema = @Schema(implementation = SiteDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error — name or location missing", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content)
    })
    public ResponseEntity<SiteDto> createSite(@Valid @RequestBody SiteDto siteDto) {
        log.info("Received request to create site with name: {}", siteDto.getName());
        SiteDto created = siteService.createSite(siteDto);
        log.info("Site created successfully with ID: {}", created.getSiteId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'RESEARCH_SCIENTIST', 'REGULATORY_OFFICER', 'LAB_TECHNICIAN', 'INVESTIGATOR')")
    @Operation(summary = "Retrieve all clinical sites", description = "Returns a list of all registered clinical trial sites.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Site list returned successfully", content = @Content(schema = @Schema(implementation = SiteDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — insufficient role", content = @Content)
    })
    public ResponseEntity<List<SiteDto>> getAllSites(
            @Parameter(description = "Allocation status to filter by (ACTIVE, COMPLETED, ALL)", example = "ACTIVE")
            @RequestParam(value = "status", required = false, defaultValue = "ACTIVE") String status) {
        log.info("Received request to fetch all sites with status: {}", status);
        List<SiteDto> sites = siteService.getAllSites(status);
        log.info("Successfully fetched all sites. Count: {}", sites.size());
        return ResponseEntity.ok(sites);
    }

    @GetMapping("/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Retrieve soft-deleted sites (Admin only)", description = "Returns site records that have been soft-deleted. Deleted records are excluded from all normal site endpoints.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Deleted site list returned successfully", content = @Content(schema = @Schema(implementation = SiteDto.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content)
    })
    public ResponseEntity<List<SiteDto>> getDeletedSites() {
        log.info("Received request to fetch soft-deleted sites");
        List<SiteDto> sites = siteService.getDeletedSites();
        log.info("Successfully fetched deleted sites. Count: {}", sites.size());
        return ResponseEntity.ok(sites);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER')")
    @Operation(summary = "Update site details (Admin, CTM)", description = "Updates site name, location, status, and investigator assignment. "
            +
            "**The {id} path parameter is the siteId (STE-XXXX format)**. " +
            "Note: investigatorName is server-populated and should NOT be sent in the request body. " +
            "Clinical Trial Managers (CTM) are restricted to modifying only the Site Status; modifying other master details will return a 400 Bad Request.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Site updated successfully", content = @Content(schema = @Schema(implementation = SiteDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin or CTM role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Site not found", content = @Content)
    })
    public ResponseEntity<SiteDto> updateSite(
            @Parameter(description = "Site ID (STE-XXXX format)", example = "STE-0001", required = true) @PathVariable("id") String id,
            @Valid @RequestBody SiteDto siteDto) {
        log.info("Received request to update site ID: {}", id);
        SiteDto updated = siteService.updateSite(id, siteDto);
        log.info("Successfully updated site ID: {}", id);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a site (Admin only)", description = "Permanently removes the site record. **The {id} path parameter is the siteId (STE-XXXX format)**.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Site deleted successfully — no content returned"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — Admin role required", content = @Content),
            @ApiResponse(responseCode = "404", description = "Site not found", content = @Content)
    })
    public ResponseEntity<Void> deleteSite(
            @Parameter(description = "Site ID (STE-XXXX format)", example = "STE-0001", required = true) @PathVariable("id") String id) {
        log.info("Received request to delete site ID: {}", id);
        siteService.deleteSite(id);
        log.info("Successfully deleted site ID: {}", id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/allocations")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'RESEARCH_SCIENTIST', 'REGULATORY_OFFICER', 'INVESTIGATOR')")
    @Operation(summary = "Retrieve site allocations with filtration (Admin, Manager, Scientist, Regulatory Officer, or Investigator)", 
               description = "Returns investigator-site allocations with filters. Allows filtering by investigatorId and status (ACTIVE, INACTIVE, ALL).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Site allocations returned successfully", content = @Content(schema = @Schema(implementation = SiteAllocationDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid status filter", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content)
    })
    public ResponseEntity<List<SiteAllocationDto>> getSiteAllocations(
            @Parameter(description = "Investigator ID to filter by", example = "USR-0001")
            @RequestParam(value = "investigatorId", required = false) String investigatorId,
            @Parameter(description = "Status to filter by (ACTIVE, INACTIVE, COMPLETED, ALL)", example = "ACTIVE")
            @RequestParam(value = "status", required = false, defaultValue = "ACTIVE") String status) {
        log.info("Received request to fetch site allocations. investigatorId: {}, status: {}", investigatorId, status);
        List<SiteAllocationDto> allocations = siteService.getSiteAllocations(investigatorId, status);
        log.info("Successfully fetched site allocations. Count: {}", allocations.size());
        return ResponseEntity.ok(allocations);
    }
}