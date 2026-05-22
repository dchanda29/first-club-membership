package com.firstclub.membership.entity;

import com.firstclub.membership.enums.MembershipPlan;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.enums.SubscriptionStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a user's active or historical membership subscription.
 *
 * DESIGN NOTES:
 * - A user can have multiple subscriptions over time (history) but only ONE
 *   ACTIVE subscription at any point. This is enforced at the service layer
 *   rather than DB (avoids complex partial-unique index across statuses).
 *
 * - tier is mutable: it changes via scheduled tier evaluation or manual
 *   upgrade/downgrade without creating a new subscription record. This
 *   keeps billing continuity (startDate/endDate unchanged).
 *
 * - amountPaid is stored for audit trail. The source-of-truth price lives
 *   in TierConfig (application.yml) but we snapshot it at purchase time to
 *   handle future price changes gracefully.
 *
 * - version (optimistic locking): prevents lost-update if two concurrent
 *   requests (e.g., tier upgrade + plan change) hit the same subscription.
 *   Spring Data JPA will throw OptimisticLockException on conflict → caller
 *   retries. This is safer than PESSIMISTIC locks which can deadlock.
 */
@Entity
@Table(name = "subscriptions",
       indexes = {
           @Index(name = "idx_subscription_user", columnList = "user_id"),
           @Index(name = "idx_subscription_status", columnList = "status"),
           @Index(name = "idx_subscription_expiry", columnList = "end_date")
       })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MembershipPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MembershipTier tier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    /** Snapshot of price paid — immutable after creation */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amountPaid;

    /** Tracks the reason for last tier change for audit/support */
    private String tierChangeReason;

    /** Optimistic lock version — see class-level Javadoc */
    @Version
    private Long version;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public boolean isActive() {
        return this.status == SubscriptionStatus.ACTIVE
               && !this.endDate.isBefore(LocalDate.now());
    }
}
