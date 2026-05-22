package com.firstclub.membership.enums;

/**
 * Business-defined user segments used for tier eligibility overrides.
 *
 * WHY COHORT: Some users (e.g., employees, influencers, early adopters) should
 * receive PLATINUM tier regardless of order history. The cohort field on User
 * lets us express this without hardcoding user IDs anywhere.
 *
 * Extensible: add new cohorts here and update TierEvaluationService rules.
 */
public enum UserCohort {
    REGULAR,
    PREMIUM_COHORT,   // auto-elevates to GOLD minimum
    VIP_COHORT        // auto-elevates to PLATINUM
}
