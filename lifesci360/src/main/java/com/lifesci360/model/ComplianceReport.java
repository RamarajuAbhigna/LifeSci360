package com.lifesci360.model;

import jakarta.persistence.*;
import lombok.*;
import com.lifesci360.config.PrefixedIdGenerator;
import java.time.LocalDateTime;

@Entity
@Table(name = "ComplianceReport")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceReport {

    @Id
    @GeneratedValue(generator = "prefixed-id-generator")
    @org.hibernate.annotations.GenericGenerator(
            name = "prefixed-id-generator",
            type = PrefixedIdGenerator.class
    )
    @Column(name = "ReportID")
    private String reportId;

    @Column(name = "Scope", nullable = false, length = 100)
    private String scope;

    @Lob
    @Column(name = "Metrics", columnDefinition = "TEXT")
    private String metrics;

    @Column(name = "GeneratedDate", nullable = false)
    private LocalDateTime generatedDate;
}
