package com.lifesci360.model;

import com.lifesci360.constant.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import com.lifesci360.config.PrefixedIdGenerator;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Where;
import java.time.LocalDateTime;

@Entity
@Table(name = "User")
@Where(clause = "is_deleted = false")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(generator = "prefixed-id-generator")
    @org.hibernate.annotations.GenericGenerator(
            name = "prefixed-id-generator",
            type = PrefixedIdGenerator.class
    )
    @Column(name = "UserID")
    private String id;
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(name = "Email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "first_name", length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "Role")
    private Role role;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "Phone", nullable = false, unique = true, length = 20)
    @Builder.Default
    private String phoneNumber = "000-000-0000";

    @Column(name = "status", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "AssignedSiteID")
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Site assignedSite;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;
}