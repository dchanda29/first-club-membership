package com.firstclub.membership.entity;

import com.firstclub.membership.enums.MembershipTier;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Configurable benefits and promotion criteria for each membership tier.
 *
 * DESIGN DECISION — DB-backed vs application.yml config:
 *
 * We seed from application.yml at startup (via DataSeeder) but store in DB so that:
 * 1. Business teams can update discount %, thresholds via an Admin API without
 *    a code deploy or restart.
 * 2. The running application always reads from DB (cached), not the stale YAML.
 * 3. History of config changes can be tracked with an audit table (future work).
 *
 * The YAML values serve as the "factory defaults" loaded on first startup.
 *
 * CACHING: TierConfig is read extremely frequently (every order, every API call)
 * but changes very rarely. It is cached in-memory with a 10-min TTL
 * (see @Cacheable in TierConfigService). Cache is invalidated on any update.
 */
@Entity
@Table(name = "tier_configs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TierConfig {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MembershipTier tier;

    /** Minimum number of orders in current month to qualify */
    @Column(nullable = false)
    private Integer minOrders;

    /** Minimum total spend in current month (INR) to qualify */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minMonthlySpend;

    /** Discount percentage applied on eligible items */
    @Column(nullable = false)
    private Integer discountPercent;

    /**
     * Free delivery threshold:
     *   0 = always free delivery
     *   >0 = free delivery only on orders above this amount
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal freeDeliveryThreshold;

    /** Whether this tier gets priority customer support */
    @Column(nullable = false)
    @Builder.Default
    private Boolean prioritySupport = false;

    /** Exclusive deals access flag */
    @Column(nullable = false)
    @Builder.Default
    private Boolean exclusiveDealsAccess = false;

    /** Early sale access flag */
    @Column(nullable = false)
    @Builder.Default
    private Boolean earlySaleAccess = false;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
