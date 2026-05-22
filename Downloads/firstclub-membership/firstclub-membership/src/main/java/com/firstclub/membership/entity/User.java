package com.firstclub.membership.entity;

import com.firstclub.membership.enums.UserCohort;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Core user entity.
 *
 * DESIGN NOTES:
 * - String ID (UUID): avoids sequential ID guessing in APIs and allows
 *   distributed generation without a DB round-trip.
 * - cohort: drives tier override logic without coupling user data to
 *   membership business rules. New cohorts can be added without schema change.
 * - OneToMany(mappedBy): subscriptions are always loaded lazily to avoid
 *   N+1 queries; fetch explicitly only when needed.
 */
@Entity
@Table(name = "users",
       uniqueConstraints = @UniqueConstraint(columnNames = "email"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private UserCohort cohort = UserCohort.REGULAR;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Subscription> subscriptions = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
