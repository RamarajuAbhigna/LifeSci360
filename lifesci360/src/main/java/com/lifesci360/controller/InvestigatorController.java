package com.lifesci360.controller;

import com.lifesci360.dto.InvestigatorOverviewDto;
import com.lifesci360.security.CustomUserDetails;
import com.lifesci360.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/investigators")
@Tag(name = "Investigators", description = "Investigator Overview Management APIs")
@Slf4j
public class InvestigatorController {

    private final UserService userService;

    public InvestigatorController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{investigatorId}/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'RESEARCH_SCIENTIST', 'REGULATORY_OFFICER', 'INVESTIGATOR')")
    @Operation(
            summary = "Retrieve Investigator Overview (Admin, Manager, Scientist, Regulatory Officer, or Self-Investigator)",
            description = "Provides a single endpoint that aggregates an investigator's profile details, assigned Site, Allocation IDs, associated Protocols, and Patient cohorts enrolled. " +
                    "ROLE_ADMIN, ROLE_CLINICAL_TRIAL_MANAGER, ROLE_DATA_MANAGER, ROLE_RESEARCH_SCIENTIST, and ROLE_REGULATORY_OFFICER have full search access. " +
                    "ROLE_INVESTIGATOR is restricted to retrieving ONLY their own overview. " +
                    "ROLE_LAB_TECHNICIAN has no access."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Overview retrieved successfully",
                    content = @Content(schema = @Schema(implementation = InvestigatorOverviewDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request — specified ID is not a registered Investigator", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden — role not allowed, or Investigator attempting to view another investigator's details", content = @Content),
            @ApiResponse(responseCode = "404", description = "Investigator not found with the given ID", content = @Content)
    })
    public ResponseEntity<InvestigatorOverviewDto> getInvestigatorOverview(
            @Parameter(description = "Business ID of the investigator", example = "INV-0001", required = true)
            @PathVariable("investigatorId") String investigatorId) {
        log.info("Received request to fetch investigator overview for ID: {}", investigatorId);

        // Enforce Investigator Self-Access Only Constraint
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isInvestigator = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INVESTIGATOR"));
            if (isInvestigator) {
                CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
                if (!userDetails.getUser().getId().equalsIgnoreCase(investigatorId)) {
                    log.warn("Access denied: investigator {} attempted to access overview of {}", auth.getName(), investigatorId);
                    throw new AccessDeniedException("Access Denied: Investigators may only retrieve their own overview.");
                }
            }
        }

        // Delegate everything to your integrated UserService, which handles the database data cleanly
        InvestigatorOverviewDto overview = userService.getInvestigatorOverview(investigatorId);
        log.info("Successfully fetched investigator overview for ID: {}", investigatorId);
        return ResponseEntity.ok(overview);
    }
}