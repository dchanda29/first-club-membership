package com.firstclub.membership.service;

import com.firstclub.membership.dto.response.Responses.TierEvaluationResult;
import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.enums.MembershipTier;

import java.util.List;

/**
 * Responsible for determining the correct tier for a user based on
 * configurable promotion/demotion criteria.
 *
 * Separated from MembershipService for Single Responsibility:
 * - MembershipService handles subscription lifecycle (create/cancel/change).
 * - TierEvaluationService handles the business rules for tier computation.
 *
 * This makes the evaluation logic independently testable and replaceable
 * (e.g., swap rule engine for ML-based scoring in the future).
 */
public interface TierEvaluationService {

    /**
     * Compute the eligible tier for a user based on:
     * 1. Cohort override (VIP → PLATINUM, PREMIUM → GOLD min)
     * 2. Monthly order count vs threshold
     * 3. Monthly spend vs threshold
     *
     * Returns the highest tier the user qualifies for.
     */
    MembershipTier computeEligibleTier(String userId);

    /**
     * Run tier evaluation for a single subscription and persist if changed.
     */
    TierEvaluationResult evaluateAndUpdate(Subscription subscription);

    /**
     * Bulk nightly evaluation — called by the scheduler.
     * Returns summary of all tier changes made.
     */
    List<TierEvaluationResult> runBulkEvaluation();
}
