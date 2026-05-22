package com.firstclub.membership.repository;

import com.firstclub.membership.entity.OrderSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface OrderSummaryRepository extends JpaRepository<OrderSummary, Long> {

    Optional<OrderSummary> findByUserIdAndYearMonth(String userId, String yearMonth);

    /**
     * Atomic increment for order count and spend.
     *
     * WHY: If two order events arrive concurrently (e.g., Kafka consumer with
     * 2 partitions), a read-modify-write cycle would lose one update.
     * A single UPDATE statement is atomic at the DB level.
     *
     * Also updates lastUpdatedAt for observability.
     */
    @Modifying
    @Query("UPDATE OrderSummary o SET " +
           "o.orderCount = o.orderCount + 1, " +
           "o.totalSpend = o.totalSpend + :amount, " +
           "o.lastUpdatedAt = CURRENT_TIMESTAMP " +
           "WHERE o.user.id = :userId AND o.yearMonth = :yearMonth")
    int incrementOrderStats(@Param("userId") String userId,
                            @Param("yearMonth") String yearMonth,
                            @Param("amount") BigDecimal amount);
}
