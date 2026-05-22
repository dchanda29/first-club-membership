package com.firstclub.membership.enums;

/**
 * Lifecycle states of a subscription.
 *
 * State machine:
 *   ACTIVE → CANCELLED  (user cancels; benefits stop immediately per policy)
 *   ACTIVE → EXPIRED    (scheduler marks expired subscriptions nightly)
 *   ACTIVE → ACTIVE     (upgrade/downgrade keeps subscription ACTIVE, adjusts tier)
 *
 * PENDING is reserved for async payment confirmation flows (future extension).
 */
public enum SubscriptionStatus {
    ACTIVE,
    CANCELLED,
    EXPIRED,
    PENDING
}
