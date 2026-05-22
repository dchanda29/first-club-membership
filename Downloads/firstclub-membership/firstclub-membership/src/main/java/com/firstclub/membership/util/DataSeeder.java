package com.firstclub.membership.util;

import com.firstclub.membership.config.MembershipProperties;
import com.firstclub.membership.entity.TierConfig;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.repository.TierConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds TierConfig rows from application.yml on first startup.
 *
 * WHY CommandLineRunner over @PostConstruct:
 * - CommandLineRunner runs after the full application context is ready,
 *   including all @Transactional proxies.
 * - @PostConstruct runs during bean initialization which can cause issues
 *   with unfinished JPA/transaction setup.
 *
 * Idempotent: skips seeding if records already exist (safe for restart).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final TierConfigRepository tierConfigRepository;
    private final MembershipProperties membershipProperties;

    @Override
    public void run(String... args) {
        if (tierConfigRepository.count() > 0) {
            log.info("TierConfig already seeded, skipping.");
            return;
        }

        for (MembershipTier tier : MembershipTier.values()) {
            MembershipProperties.TierProps props = membershipProperties.getTierProps(tier);
            if (props == null) {
                log.warn("No config found for tier {} in application.yml", tier);
                continue;
            }

            TierConfig config = TierConfig.builder()
                .tier(tier)
                .minOrders(props.getMinOrders())
                .minMonthlySpend(props.getMinMonthlySpend())
                .discountPercent(props.getDiscountPercent())
                .freeDeliveryThreshold(props.getDeliveryFreeThreshold())
                .prioritySupport(props.isPrioritySupport())
                .exclusiveDealsAccess(tier == MembershipTier.GOLD || tier == MembershipTier.PLATINUM)
                .earlySaleAccess(tier == MembershipTier.PLATINUM)
                .build();

            tierConfigRepository.save(config);
            log.info("Seeded TierConfig for tier={}", tier);
        }
    }
}
