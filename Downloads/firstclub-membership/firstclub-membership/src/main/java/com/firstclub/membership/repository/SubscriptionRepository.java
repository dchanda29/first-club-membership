package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data access for Subscription.
 *
 * WHY JPQL over native SQL:
 * - JPQL is portable across DB vendors (H2 in dev, MySQL in prod).
 * - Native SQL is used only for bulk updates (markExpired) where JPQL
 *   doesn't support batch UPDATE with subqueries efficiently.
 */
@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    /** Fetch the single active subscription for a user. Business rule: max 1 active. */
    @Query("SELECT s FROM Subscription s WHERE s.user.id = :userId AND s.status = 'ACTIVE'")
    Optional<Subscription> findActiveByUserId(@Param("userId") String userId);

    /** Full subscription history for a user (support / audit use). */
    @Query("SELECT s FROM Subscription s WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<Subscription> findAllByUserId(@Param("userId") String userId);

    /**
     * Bulk expire subscriptions past their end date.
     * Called by the nightly scheduler.
     *
     * @Modifying + @Transactional required for DML in JPQL.
     * clearAutomatically=true: flushes 1st-level cache so subsequent reads
     * in the same transaction see updated state.
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Subscription s SET s.status = 'EXPIRED' " +
           "WHERE s.status = 'ACTIVE' AND s.endDate < :today")
    int markExpiredSubscriptions(@Param("today") LocalDate today);

    /**
     * Find all active subscriptions for bulk tier re-evaluation.
     * Loaded with user JOIN FETCH to avoid N+1 in the scheduler loop.
     */
    @Query("SELECT s FROM Subscription s JOIN FETCH s.user WHERE s.status = 'ACTIVE'")
    List<Subscription> findAllActiveWithUser();

    boolean existsByUserIdAndStatus(String userId, SubscriptionStatus status);
}
