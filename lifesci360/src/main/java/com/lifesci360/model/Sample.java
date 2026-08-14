package com.lifesci360.model;

import com.lifesci360.constant.SampleStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

@Entity
@Table(name = "Sample")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Sample {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "SampleID")
    private String sampleId; // ✅ Switched from Long to String to align with your custom prefix key engine

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ProtocolID", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Protocol protocol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PatientID", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SiteID", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Site site;

    @Column(name = "CollectedDate", nullable = true)
    private LocalDate collectedDate;

    @Column(name = "sample_type", nullable = false, length = 100)
    private String sampleType;

    @Column(name = "Status", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SampleStatus status = SampleStatus.REQUESTED;

    @Column(name = "requested_tests")
    private String requestedTests;

    @Column(name = "collected_by", nullable = true, length = 50)
    private String collectedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by", nullable = true, length = 50)
    private String updatedBy;

    @Column(name = "updated_at", nullable = true)
    private LocalDateTime updatedAt;
}