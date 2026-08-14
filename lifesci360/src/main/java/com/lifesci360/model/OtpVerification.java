package com.lifesci360.model;

import jakarta.persistence.*;
import lombok.*;
import com.lifesci360.config.PrefixedIdGenerator;
import java.time.LocalDateTime;

@Entity
@Table(name = "otp_verifications")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpVerification {

    @Id
    @GeneratedValue(generator = "prefixed-id-generator")
    @org.hibernate.annotations.GenericGenerator(
            name = "prefixed-id-generator",
            type = PrefixedIdGenerator.class
    )
    @Column(name = "otp_id")
    private String otpId;

    @Column(nullable = false, length = 100)
    private String email;

    @Column(name = "otp_code", nullable = false, length = 10)
    private String otpCode;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(nullable = false)
    @Builder.Default
    private boolean verified = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
