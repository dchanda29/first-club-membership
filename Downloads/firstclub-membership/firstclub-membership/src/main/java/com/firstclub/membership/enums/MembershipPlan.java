package com.firstclub.membership.enums;

/**
 * Represents the billing cycle / duration of a membership subscription.
 *
 * WHY ENUM: Plans are a closed set defined by business. Storing them as an enum
 * avoids "magic strings" in the DB and gives compile-time safety.
 * Duration is carried in application.yml (membership.plan.*) so pricing
 * can change without a code deploy.
 */
public enum MembershipPlan {
    MONTHLY,
    QUARTERLY,
    YEARLY
}
