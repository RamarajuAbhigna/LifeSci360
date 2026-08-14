package com.lifesci360.controller;

import com.lifesci360.dto.NotificationDto;
import com.lifesci360.service.NotificationService;
import jakarta.validation.Valid;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications & Alerts", description = "Redesigned centralized Notification and Alert management APIs supporting Inbox, Outbox, and Multi-Recipient broadcasts.")
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;
    private final com.lifesci360.service.SystemNotificationService systemNotificationService;

    public NotificationController(NotificationService notificationService,
                                  com.lifesci360.service.SystemNotificationService systemNotificationService) {
        this.notificationService = notificationService;
        this.systemNotificationService = systemNotificationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLINICAL_TRIAL_MANAGER')")
    @Operation(summary = "Compose and send a notification (Admin/CTM only)", description = "Creates a notification and broadcasts it to target users, roles, or sites.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notification composed and sent successfully", content = @Content(schema = @Schema(implementation = NotificationDto.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or no valid recipient resolved", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden - Admin or CTM role required", content = @Content)
    })
    public ResponseEntity<NotificationDto> createNotification(@Valid @RequestBody NotificationDto dto) {
        log.info("Received request to compose notification: {}", dto.getTitle());
        NotificationDto created = notificationService.createNotification(dto);
        log.info("Notification composed successfully with ID: {}", created.getNotificationId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Retrieve user received (Inbox) or sent (Outbox) notifications", description = "Retrieves a list of notifications. Use mode='inbox' for received alerts, and mode='outbox' for notifications composed by the logged-in user.")
    public ResponseEntity<List<NotificationDto>> getMyNotifications(
            @Parameter(description = "Retrieve all system notifications (Admins only, legacy parameter)")
            @RequestParam(name = "all", required = false, defaultValue = "false") boolean all,
            @Parameter(description = "Query mode: 'inbox' (received) or 'outbox' (sent)", example = "inbox")
            @RequestParam(name = "mode", required = false, defaultValue = "inbox") String mode,
            @Parameter(description = "Filter by read/unread status (Inbox only)", example = "UNREAD")
            @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "Filter by category", example = "PATIENT")
            @RequestParam(name = "category", required = false) String category,
            @Parameter(description = "Filter by priority", example = "HIGH")
            @RequestParam(name = "priority", required = false) String priority,
            @Parameter(description = "Search title and message contents", example = "visit")
            @RequestParam(name = "search", required = false) String search) {

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        log.info("Received request to fetch notifications for: {}, mode: {}, all: {}, status: {}, category: {}, priority: {}, search: {}",
                username, mode, all, status, category, priority, search);

        // Keep legacy fallback support for admin 'all = true' check
        boolean hasStatus = status != null && !status.trim().isEmpty();
        if (all && isAdmin) {
            return ResponseEntity.ok(hasStatus
                    ? notificationService.getAllNotificationsByStatus(status)
                    : notificationService.getAllNotifications());
        }

        if ("outbox".equalsIgnoreCase(mode)) {
            return ResponseEntity.ok(notificationService.searchOutbox(username, category, priority, search));
        }

        return ResponseEntity.ok(notificationService.searchInbox(username, status, category, priority, search));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as READ", description = "Updates received status of recipient notification record to READ.")
    public ResponseEntity<NotificationDto> markAsRead(
            @Parameter(description = "Notification recipient ID", required = true)
            @PathVariable("id") String id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        log.info("Received request to mark notification recipient {} as READ by user: {}", id, username);
        NotificationDto updated = notificationService.markAsRead(id, username, isAdmin);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/unread")
    @Operation(summary = "Mark a notification as UNREAD", description = "Updates received status of recipient notification record to UNREAD.")
    public ResponseEntity<NotificationDto> markAsUnread(
            @Parameter(description = "Notification recipient ID", required = true)
            @PathVariable("id") String id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        log.info("Received request to mark notification recipient {} as UNREAD by user: {}", id, username);
        NotificationDto updated = notificationService.markAsUnread(id, username, isAdmin);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a notification", description = "Removes a recipient copy (from Inbox) or the main notification record (from Outbox, deletes all recipient copies).")
    public ResponseEntity<Void> deleteNotification(
            @Parameter(description = "Notification ID or Recipient ID", required = true)
            @PathVariable("id") String id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        log.info("Received request to delete notification ID: {} by user: {}", id, username);
        notificationService.deleteNotification(id, username, isAdmin);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark all notifications as READ", description = "Updates status of all unread notifications to READ for the current user.")
    public ResponseEntity<Void> markAllAsRead() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        log.info("Received request to mark all notifications as READ for user: {}", username);
        notificationService.markAllAsRead(username);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/trigger-system-events")
    @Operation(summary = "Trigger System Notification Events", description = "Manually run the system event checks for notifications.")
    public ResponseEntity<String> triggerSystemEvents() {
        log.info("Manually triggering system events...");
        systemNotificationService.checkSystemEvents();
        return ResponseEntity.ok("System events triggered successfully.");
    }
}
