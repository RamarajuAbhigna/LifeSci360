package com.lifesci360.model;

import com.lifesci360.constant.NotificationCategory;
import com.lifesci360.constant.NotificationPriority;
import jakarta.persistence.*;
import lombok.*;
import com.lifesci360.config.PrefixedIdGenerator;
import java.time.LocalDateTime;

@Entity
@Table(name = "Notification")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(generator = "prefixed-id-generator")
    @org.hibernate.annotations.GenericGenerator(
            name = "prefixed-id-generator",
            type = PrefixedIdGenerator.class
    )
    @Column(name = "NotificationID")
    private String notificationId;

    @Column(name = "Title", nullable = false)
    private String title;
    @Column(name = "Message", columnDefinition = "TEXT", nullable = false)
    private String message;

    @Column(name = "Priority", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private NotificationPriority priority;

    @Column(name = "Category", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private NotificationCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SenderID", nullable = true)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private User sender;

    @Column(name = "CreatedDate", nullable = false)
    private LocalDateTime createdDate;

    // Redesigned target fields to store user-friendly compose inputs for the outbox
    @Column(name = "TargetUserIds", length = 1000)
    private String targetUserIds;

    @Column(name = "TargetRoles", length = 1000)
    private String targetRoles;

    @Column(name = "TargetSites", length = 1000)
    private String targetSites;

    @Column(name = "RecipientSummary")
    private String recipientSummary;

    /**
     * Legacy 'status' column retained from the original schema.
     * Hibernate's DDL-update mode never drops orphaned columns, so this
     * mapping ensures a value is always provided on INSERT.
     * Per-user read/unread tracking is handled by NotificationRecipient.status.
     */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "SENT";
}

