package com.lifesci360.model;

import com.lifesci360.constant.VisitStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import org.hibernate.annotations.Where;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "Visit")
@Where(clause = "is_deleted = false")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"patient", "protocol"})
@EqualsAndHashCode(exclude = {"patient", "protocol"})
public class Visit {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "VisitID")
    private String visitId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PatientID", nullable = false)
    @JsonIgnore
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ProtocolID", nullable = false)
    @JsonIgnore
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Protocol protocol;

    @Column(name = "visit_name", nullable = false, length = 100)
    private String visitName;

    @Column(name = "VisitDate", nullable = false)
    private LocalDate visitDate;

    @Column(name = "Status", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private VisitStatus status = VisitStatus.SCHEDULED;

    @Lob
    @Column(name = "Notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;
}
