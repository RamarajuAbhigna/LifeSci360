package com.lifesci360.model;

import com.lifesci360.constant.SiteStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Where;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "SiteAllocation",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_site_investigator", columnNames = {"SiteID", "UserID"})
        }
)
@Where(clause = "is_deleted = false")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteAllocation {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "AllocationID")
    private String allocationId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "SiteID", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Site site;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "UserID", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private User investigator;

    @Column(name = "Status", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SiteStatus status = SiteStatus.ACTIVE;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;
}
