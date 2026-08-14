package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Notification record")
public class NotificationDto {

    @Schema(description = "ID of the notification or recipient record", example = "RCP-0001")
    private String notificationId;

    @NotBlank(message = "Title is required")
    @Schema(description = "Title of the notification", example = "Scheduled Visit Rescheduled")
    private String title;

    @NotBlank(message = "Notification message is required")
    @Schema(description = "Message body content", example = "Visit has been rescheduled to tomorrow.")
    private String message;

    @NotBlank(message = "Priority is required")
    @Schema(description = "Priority of notification", allowableValues = {"LOW", "MEDIUM", "HIGH", "CRITICAL"}, example = "MEDIUM")
    private String priority;

    @NotBlank(message = "Category is required")
    @Schema(description = "Category of notification", allowableValues = {"GENERAL", "PROTOCOL", "PATIENT", "LABORATORY", "SAMPLE", "VISIT", "COMPLIANCE", "SYSTEM"}, example = "GENERAL")
    private String category;

    @Schema(description = "Status of notification", allowableValues = {"UNREAD", "READ"}, example = "UNREAD")
    private String status;

    @Schema(description = "Timestamp when notification was created", example = "2026-06-12T07:55:00")
    private LocalDateTime createdDate;

    // Sender information
    @Schema(description = "Username of the sender", example = "admin")
    private String senderUsername;

    @Schema(description = "Role of the sender", example = "ADMIN")
    private String senderRole;

    // Recipients configuration (for composing notifications)
    @Schema(description = "List of user IDs to send to", example = "[\"USR-0001\"]")
    private List<String> targetUserIds;

    @Schema(description = "List of roles to send to", example = "[\"ROLE_LAB_TECHNICIAN\"]")
    private List<String> targetRoles;

    @Schema(description = "List of site IDs to send to", example = "[\"STE-0001\"]")
    private List<String> targetSiteIds;

    // Statistics for sent notifications (Outbox)
    @Schema(description = "Total number of unique recipients", example = "12")
    private Integer totalRecipients;

    @Schema(description = "Number of recipients who have read the notification", example = "5")
    private Integer readCount;

    @Schema(description = "A dynamic text summary of the recipients", example = "Lab Technicians, STE-0001")
    private String recipientSummary;
}
