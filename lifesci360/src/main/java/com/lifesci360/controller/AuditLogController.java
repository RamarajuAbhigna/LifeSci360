package com.lifesci360.controller;

import com.lifesci360.dto.AuditLogDto;
import com.lifesci360.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/audit-logs")
@Tag(name = "Audit Logs", description = "System Audit Logging APIs — Read-only access to the system's complete activity and compliance audit trail")
@Slf4j
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'REGULATORY_OFFICER')")
    @Operation(
        summary = "Retrieve all system audit logs (Admin, Regulatory Officer only)",
        description = "Returns the complete chronological audit trail of all system actions, including login events, data modifications, and status transitions. " +
            "This endpoint is read-only and returns server-generated data only."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Audit log list returned successfully",
            content = @Content(schema = @Schema(implementation = AuditLogDto.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized — JWT token missing or invalid", content = @Content),
        @ApiResponse(responseCode = "403", description = "Forbidden — Admin or Regulatory Officer role required", content = @Content)
    })
    public ResponseEntity<List<AuditLogDto>> getAllAuditLogs() {
        log.info("Received request to fetch all audit logs");
        List<AuditLogDto> logs = auditLogService.getAllLogs();
        log.info("Successfully fetched audit logs. Count: {}", logs.size());
        return ResponseEntity.ok(logs);
    }
}
