package com.lifesci360.model;

import com.lifesci360.constant.SiteStatus;
import com.lifesci360.config.PrefixedIdGenerator;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Where;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "Site",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_site_name_location", columnNames = {"Name", "Location"})
        }
)
@Where(clause = "is_deleted = false")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Site {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "SiteID")
    private String siteId;

    @Column(name = "Name", nullable = false, length = 100)
    private String name;

    @Column(name = "Location", nullable = false)
    private String location;

    @Column(name = "Status", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SiteStatus status = SiteStatus.ACTIVE;

    @OneToMany(mappedBy = "assignedSite", fetch = FetchType.LAZY)
    @Builder.Default
    private java.util.List<User> labTechnicians = new java.util.ArrayList<>();

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;
}