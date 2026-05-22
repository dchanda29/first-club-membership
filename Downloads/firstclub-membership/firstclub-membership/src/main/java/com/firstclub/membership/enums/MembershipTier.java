package com.firstclub.membership.enums;

/**
 * Membership tiers in ascending order of benefits.
 *
 * ORDINAL usage: We intentionally use ordinal comparison (SILVER < GOLD < PLATINUM)
 * to determine upgrade vs downgrade direction. Order matters — do NOT reorder values.
 *
 * Tier promotion criteria (configurable in application.yml):
 *   SILVER   → default entry tier
 *   GOLD     → min 5 orders OR ₹2000 monthly spend
 *   PLATINUM → min 15 orders OR ₹5000 monthly spend OR VIP/PREMIUM cohort
 */
public enum MembershipTier {
    SILVER,
    GOLD,
    PLATINUM;

    public boolean isHigherThan(MembershipTier other) {
        return this.ordinal() > other.ordinal();
    }

    public boolean isLowerThan(MembershipTier other) {
        return this.ordinal() < other.ordinal();
    }
}
