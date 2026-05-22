package com.firstclub.membership.controller;

import com.firstclub.membership.dto.response.Responses.*;
import com.firstclub.membership.entity.TierConfig;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.service.TierConfigService;
import com.firstclub.membership.service.TierEvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin-only APIs for internal operations.
 *
 * In production: secure with Spring Security role-based access (ROLE_ADMIN).
 * For demo purposes, all endpoints are open.
 *
 * Endpoints:
 *   GET  /admin/tiers            → view all tier configs
 *   PUT  /admin/tiers/{tier}     → update tier benefits/thresholds
 *   POST /admin/evaluate-tiers   → manually trigger tier evaluation (e.g., for testing)
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Internal admin APIs for tier configuration and manual operations")
public class AdminController {

    private final TierConfigService tierConfigService;
    private final TierEvaluationService tierEvaluationService;

    @GetMapping("/tiers")
    @Operation(summary = "Get all tier configurations")
    public ResponseEntity<ApiResponse<List<TierConfig>>> getAllTierConfigs() {
        return ResponseEntity.ok(ApiResponse.ok(tierConfigService.getAllConfigs()));
    }

    @GetMapping("/tiers/{tier}")
    @Operation(summary = "Get configuration for a specific tier")
    public ResponseEntity<ApiResponse<TierConfig>> getTierConfig(@PathVariable MembershipTier tier) {
        return ResponseEntity.ok(ApiResponse.ok(tierConfigService.getConfig(tier)));
    }

    @PutMapping("/tiers/{tier}")
    @Operation(summary = "Update tier configuration (benefits, thresholds, discounts)")
    public ResponseEntity<ApiResponse<TierConfig>> updateTierConfig(
            @PathVariable MembershipTier tier,
            @RequestBody TierConfig updated) {
        return ResponseEntity.ok(
            ApiResponse.ok("Tier config updated", tierConfigService.updateConfig(tier, updated)));
    }

    @PostMapping("/evaluate-tiers")
    @Operation(summary = "Manually trigger tier evaluation for all active subscriptions",
               description = "Normally runs automatically at 00:05. Use this for testing or manual intervention.")
    public ResponseEntity<ApiResponse<List<TierEvaluationResult>>> triggerEvaluation() {
        List<TierEvaluationResult> results = tierEvaluationService.runBulkEvaluation();
        return ResponseEntity.ok(ApiResponse.ok("Tier evaluation complete", results));
    }

    @PostMapping("/evaluate-tiers/{userId}")
    @Operation(summary = "Evaluate and update tier for a single user")
    public ResponseEntity<ApiResponse<MembershipTier>> evaluateUserTier(@PathVariable String userId) {
        MembershipTier tier = tierEvaluationService.computeEligibleTier(userId);
        return ResponseEntity.ok(ApiResponse.ok("Computed tier for user", tier));
    }
}
