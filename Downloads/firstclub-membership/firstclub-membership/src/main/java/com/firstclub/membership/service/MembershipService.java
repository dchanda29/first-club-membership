package com.firstclub.membership.service;

import com.firstclub.membership.dto.request.Requests.*;
import com.firstclub.membership.dto.response.Responses.*;
import com.firstclub.membership.enums.MembershipTier;

import java.util.List;

/**
 * Core membership operations contract.
 *
 * WHY INTERFACE + IMPL:
 * - Decouples controller from implementation (Dependency Inversion Principle).
 * - Makes it trivial to swap implementations (e.g., mock in tests).
 * - Allows @Transactional to be declared on the impl, not the interface,
 *   keeping the contract clean.
 */
public interface MembershipService {

    /** Create a new platform user */
    UserResponse createUser(CreateUserRequest request);

    /** Get user by ID */
    UserResponse getUser(String userId);

    /** Browse all available plans and tiers */
    MembershipCatalogResponse getCatalog();

    /**
     * Subscribe a user to a plan.
     * Throws if user already has an ACTIVE subscription.
     */
    SubscriptionResponse subscribe(SubscribeRequest request);

    /**
     * Upgrade or downgrade the tier of an active subscription.
     * Plan (billing cycle) does not change.
     * Uses optimistic locking to handle concurrent requests.
     */
    SubscriptionResponse changeTier(String userId, ChangeTierRequest request);

    /**
     * Cancel the active subscription immediately.
     * No refund logic in scope; pro-rated refunds are a payment concern.
     */
    SubscriptionResponse cancelSubscription(String userId);

    /** Get the current active subscription for a user */
    SubscriptionResponse getActiveSubscription(String userId);

    /** Full subscription history for a user */
    List<SubscriptionResponse> getSubscriptionHistory(String userId);

    /**
     * Record an order event for tier evaluation.
     * In production this would be triggered by a Kafka consumer, not an API.
     */
    void recordOrder(RecordOrderRequest request);
}
