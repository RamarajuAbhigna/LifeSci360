package com.lifesci360.model;

import com.lifesci360.constant.LabResultStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "LabResult")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "sample")
@EqualsAndHashCode(exclude = "sample")
public class LabResult {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "ResultID")
    private String resultId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SampleID", nullable = false)
    @JsonIgnore
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Sample sample;

    @Column(name = "TestType", nullable = false, length = 100)
    private String testType;

    @Column(name = "ResultValue", nullable = false)
    private String resultValue;

    @Column(name = "Date", nullable = false)
    private java.time.LocalDateTime resultDate;

    @Column(name = "Status", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private LabResultStatus status = LabResultStatus.PENDING;

    @Column(name = "Severity", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private com.lifesci360.constant.Severity severity = com.lifesci360.constant.Severity.NORMAL;

    @Column(name = "notes", columnDefinition = "TEXT") // Replaced old explicit @Lob definition to maintain simple, uniform string parsing rules
    private String remarks;

    @Column(name = "recorded_by")
    private String recordedBy;
}