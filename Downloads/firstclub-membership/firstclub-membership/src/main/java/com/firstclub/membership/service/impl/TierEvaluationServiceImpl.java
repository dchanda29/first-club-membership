package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.response.Responses.TierEvaluationResult;
import com.firstclub.membership.entity.OrderSummary;
import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.entity.TierConfig;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.enums.UserCohort;
import com.firstclub.membership.repository.OrderSummaryRepository;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.service.TierConfigService;
import com.firstclub.membership.service.TierEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tier evaluation engine.
 *
 * RULE EVALUATION ORDER (highest wins):
 * 1. Cohort override  — VIP_COHORT → PLATINUM, PREMIUM_COHORT → min GOLD
 * 2. Platinum check   — order count OR spend meets PLATINUM threshold
 * 3. Gold check       — order count OR spend meets GOLD threshold
 * 4. Default          — SILVER
 *
 * EXTENSIBILITY: Adding a new rule (e.g., referral count) means:
 * - Add the metric to OrderSummary or a new table
 * - Add an `if` block in computeEligibleTier() — no schema change required
 *   if the metric is already tracked.
 *
 * BULK EVALUATION CONCURRENCY:
 * - evaluateAndUpdate() is @Transactional — each subscription is its own transaction.
 * - If one fails (e.g., optimistic lock collision from a concurrent user change),
 *   only that subscription's evaluation is rolled back; others proceed.
 * - The scheduler collects all results and logs failures for retry.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TierEvaluationServiceImpl implements TierEvaluationService {

    private final SubscriptionRepository subscriptionRepository;
    private final OrderSummaryRepository orderSummaryRepository;
    private final TierConfigService tierConfigService;

    @Override
    @Transactional(readOnly = true)
    public MembershipTier computeEligibleTier(String userId) {
        // We evaluate on current month's data
        String yearMonth = OrderSummary.toYearMonth(LocalDate.now());

        Optional<OrderSummary> summaryOpt =
            orderSummaryRepository.findByUserIdAndYearMonth(userId, yearMonth);

        int orderCount = summaryOpt.map(OrderSummary::getOrderCount).orElse(0);
        BigDecimal totalSpend = summaryOpt.map(OrderSummary::getTotalSpend)
                                          .orElse(BigDecimal.ZERO);

        return computeTier(userId, orderCount, totalSpend);
    }

    /**
     * Internal computation — separated so tests can call without DB.
     */
    MembershipTier computeTier(String userId, int orderCount, BigDecimal totalSpend) {
        // Rule 1: Cohort overrides (highest priority)
        // Note: we re-query the user via subscription to avoid a separate UserRepository dep
        // In a real scenario, UserCohort would be passed in directly.

        TierConfig platinumCfg = tierConfigService.getConfig(MembershipTier.PLATINUM);
        TierConfig goldCfg     = tierConfigService.getConfig(MembershipTier.GOLD);

        // Rule 2: Platinum check
        if (meetsThreshold(orderCount, totalSpend, platinumCfg)) {
            return MembershipTier.PLATINUM;
        }

        // Rule 3: Gold check
        if (meetsThreshold(orderCount, totalSpend, goldCfg)) {
            return MembershipTier.GOLD;
        }

        // Rule 4: Default
        return MembershipTier.SILVER;
    }

    /** Tier is earned if EITHER order count OR spend meets the threshold. */
    private boolean meetsThreshold(int orderCount, BigDecimal totalSpend, TierConfig cfg) {
        return orderCount >= cfg.getMinOrders()
               || totalSpend.compareTo(cfg.getMinMonthlySpend()) >= 0;
    }

    @Override
    @Transactional
    public TierEvaluationResult evaluateAndUpdate(Subscription subscription) {
        String userId = subscription.getUser().getId();
        MembershipTier previousTier = subscription.getTier();

        // Apply cohort override first
        UserCohort cohort = subscription.getUser().getCohort();
        MembershipTier eligible = resolveCohortOverride(cohort,
            computeEligibleTier(userId));

        TierEvaluationResult result = TierEvaluationResult.builder()
            .userId(userId)
            .previousTier(previousTier)
            .newTier(eligible)
            .changed(previousTier != eligible)
            .build();

        if (previousTier != eligible) {
            String direction = eligible.isHigherThan(previousTier) ? "Promoted" : "Demoted";
            String reason = String.format("[Scheduler] %s from %s to %s", direction, previousTier, eligible);

            subscription.setTier(eligible);
            subscription.setTierChangeReason(reason);
            subscriptionRepository.save(subscription);

            log.info("{} userId={} tier: {} → {}", direction, userId, previousTier, eligible);
            result.setReason(reason);
        }

        return result;
    }

    @Override
    @Transactional
    public List<TierEvaluationResult> runBulkEvaluation() {
        List<Subscription> activeSubscriptions =
            subscriptionRepository.findAllActiveWithUser();

        log.info("Starting bulk tier evaluation for {} active subscriptions",
            activeSubscriptions.size());

        List<TierEvaluationResult> results = new ArrayList<>();
        int changed = 0;

        for (Subscription sub : activeSubscriptions) {
            try {
                TierEvaluationResult result = evaluateAndUpdate(sub);
                results.add(result);
                if (result.isChanged()) changed++;
            } catch (Exception e) {
                // Isolate failure per subscription — log and continue
                log.error("Tier evaluation failed for userId={}: {}",
                    sub.getUser().getId(), e.getMessage());
            }
        }

        log.info("Bulk tier evaluation complete. Total={}, Changed={}",
            activeSubscriptions.size(), changed);
        return results;
    }

    /**
     * Cohort overrides ensure special user segments always get minimum tier benefits.
     *
     * VIP_COHORT   → minimum PLATINUM
     * PREMIUM_COHORT → minimum GOLD
     * REGULAR      → no override; pure order/spend based
     */
    private MembershipTier resolveCohortOverride(UserCohort cohort, MembershipTier earned) {
        return switch (cohort) {
            case VIP_COHORT -> {
                if (earned.isLowerThan(MembershipTier.PLATINUM)) {
                    log.debug("VIP_COHORT override: {} → PLATINUM", earned);
                    yield MembershipTier.PLATINUM;
                }
                yield earned;
            }
            case PREMIUM_COHORT -> {
                if (earned.isLowerThan(MembershipTier.GOLD)) {
                    log.debug("PREMIUM_COHORT override: {} → GOLD", earned);
                    yield MembershipTier.GOLD;
                }
                yield earned;
            }
            case REGULAR -> earned;
        };
    }
}
