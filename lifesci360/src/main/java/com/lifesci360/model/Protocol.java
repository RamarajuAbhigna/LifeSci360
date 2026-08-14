package com.lifesci360.model;

import com.lifesci360.constant.ProtocolStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Where;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Protocol")
@Where(clause = "is_deleted = false")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Protocol {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "ProtocolID")
    private String protocolId;

    @Column(name = "Title", nullable = false)
    private String title;

    @Column(name = "Phase", nullable = false, length = 50)
    private String phase;

    @Column(name = "StartDate")
    private LocalDate startDate;

    @Column(name = "EndDate")
    private LocalDate endDate;

    @Column(name = "Status", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ProtocolStatus status = ProtocolStatus.ACTIVE;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String objective;

    @Lob
    @Column(name = "inclusion_criteria", columnDefinition = "TEXT")
    private String inclusionCriteria;

    @Lob
    @Column(name = "exclusion_criteria", columnDefinition = "TEXT")
    private String exclusionCriteria;

    @Column(name = "study_code", unique = true, length = 100)
    private String studyCode;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "protocol", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProtocolStep> steps = new ArrayList<>();

    @OneToMany(mappedBy = "protocol", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProtocolDocument> documents = new ArrayList<>();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "protocol_allocations",
            joinColumns = @JoinColumn(name = "ProtocolID"),
            inverseJoinColumns = @JoinColumn(name = "AllocationID")
    )
    @Builder.Default
    private List<SiteAllocation> allocations = new ArrayList<>();

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;
}
