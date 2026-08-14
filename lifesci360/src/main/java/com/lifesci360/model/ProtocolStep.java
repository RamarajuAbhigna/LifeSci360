package com.lifesci360.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Where;
import java.time.LocalDateTime;

@Entity
@Table(name = "protocol_steps")
@Where(clause = "is_deleted = false")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "protocol")
@EqualsAndHashCode(exclude = "protocol")
public class ProtocolStep {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "step_id")
    private String stepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "protocol_id", nullable = false)
    @JsonIgnore
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Protocol protocol;

    @Column(name = "step_number", nullable = false)
    private Integer stepNumber;

    @Column(name = "visit_name", nullable = false, length = 100)
    private String visitName;

    @Column(name = "day_number", nullable = false)
    private Integer dayNumber;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "test_required")
    private Boolean testRequired = false;

    @Column(name = "test_name")
    private String testName;

    @Column(name = "sample_type", length = 100)
    private String sampleType;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String criteria;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;
}
