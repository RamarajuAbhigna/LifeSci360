package com.lifesci360.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "AuditLog",
        indexes = {
                @Index(name = "idx_audit_performed_at", columnList = "Timestamp"),
                @Index(name = "idx_audit_performed_by", columnList = "UserID")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "AuditID")
    private String id;

    @Column(name = "Action", nullable = false, length = 100)
    private String action;

    @Column(name = "UserID", nullable = false, length = 50)
    private String performedBy;

    @Column(name = "PerformedByRole", length = 50)
    private String performedByRole;

    @Column(name = "Timestamp", nullable = false)
    private LocalDateTime performedAt;

    @Column(name = "Details", length = 500)
    private String details;
}
