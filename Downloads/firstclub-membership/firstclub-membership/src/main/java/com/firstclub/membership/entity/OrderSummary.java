package com.firstclub.membership.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * Monthly rollup of a user's order activity.
 *
 * DESIGN DECISION — Why a separate rollup table instead of querying orders directly?
 *
 * 1. The Orders table belongs to a different bounded context (Order Service).
 *    In a microservices setup, Membership Service would receive order events
 *    via Kafka/SQS and maintain its own eventually-consistent copy.
 *
 * 2. Tier evaluation runs nightly for ALL users. Querying a large orders table
 *    for every user would be O(users × orders). A monthly rollup makes it O(users).
 *
 * 3. Immutable months: once a month closes, its summary is frozen, giving a
 *    reliable audit trail.
 *
 * CONCURRENCY: orderCount and totalSpend are updated via atomic DB increments
 * (see OrderSummaryRepository.incrementOrderStats) to avoid lost-update race
 * conditions when multiple order events arrive concurrently.
 */
@Entity
@Table(name = "order_summaries",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year_month"}),
       indexes = @Index(name = "idx_order_summary_user_month", columnList = "user_id, year_month"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * Stored as "YYYY-MM" string for simplicity and human-readable queries.
     * Alternative: store year + month as separate INT columns for range queries.
     */
    @Column(name = "year_month", nullable = false, length = 7)
    private String yearMonth;  // e.g., "2024-01"

    @Column(nullable = false)
    @Builder.Default
    private Integer orderCount = 0;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalSpend = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime lastUpdatedAt;

    /** Factory helper */
    public static String toYearMonth(java.time.LocalDate date) {
        return YearMonth.from(date).toString();  // "YYYY-MM"
    }
}
