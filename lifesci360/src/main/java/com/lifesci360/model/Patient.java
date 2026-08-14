package com.lifesci360.model;

import com.lifesci360.constant.PatientStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Where;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "Patient")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Patient {

    @Id
    @GeneratedValue(generator = "PrefixedIdGenerator")
    @org.hibernate.annotations.GenericGenerator(
            name = "PrefixedIdGenerator",
            type = com.lifesci360.config.PrefixedIdGenerator.class
    )
    @Column(name = "PatientID")
    private String patientId;

    @Column(name = "Name", nullable = false, length = 100)
    private String name;

    @Column(name = "DOB", nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, length = 10)
    private String gender;

    @Column(name = "ContactInfo")
    private String contactInfo;

    @Column(name = "phone_number", nullable = false, length = 20)
    @Builder.Default
    private String phoneNumber = "000-000-0000";

    @Column(name = "EnrollmentStatus", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private PatientStatus enrollmentStatus = PatientStatus.SCREENING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ProtocolID")
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Protocol protocol;

    @Column(name = "enrolled_by", length = 50)
    private String enrolledBy;

    @Column(name = "enrolled_date")
    private LocalDate enrolledDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

}
