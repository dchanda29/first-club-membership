package com.firstclub.membership.config;

import com.firstclub.membership.enums.MembershipTier;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Strongly-typed binding of the `membership.*` YAML block.
 *
 * WHY @ConfigurationProperties over @Value:
 * - Groups related properties under one object (IDE autocomplete + validation).
 * - Nested objects (TierProps, PlanProps) are automatically bound.
 * - Allows @Validated constraints (min, not-null) on the properties.
 *
 * These values are used at startup to seed the tier_configs table.
 * Runtime changes are made through the TierConfig DB record, not YAML.
 */
@Component
@ConfigurationProperties(prefix = "membership")
@Getter
@Setter
public class MembershipProperties {

    /** Map key matches YAML key (silver/gold/platinum). */
    private Map<String, TierProps> tier;
    private Map<String, PlanProps> plan;

    @Getter
    @Setter
    public static class TierProps {
        private int minOrders;
        private BigDecimal minMonthlySpend;
        private int discountPercent;
        private BigDecimal deliveryFreeThreshold;
        private boolean prioritySupport;
    }

    @Getter
    @Setter
    public static class PlanProps {
        private BigDecimal price;
        private int durationDays;
    }

    public PlanProps getPlanProps(String planName) {
        return plan.get(planName.toLowerCase());
    }

    public TierProps getTierProps(MembershipTier tier) {
        return this.tier.get(tier.name().toLowerCase());
    }
}
