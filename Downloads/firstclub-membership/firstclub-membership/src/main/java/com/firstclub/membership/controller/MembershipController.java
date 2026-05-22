package com.firstclub.membership.controller;

import com.firstclub.membership.dto.request.Requests.*;
import com.firstclub.membership.dto.response.Responses.*;
import com.firstclub.membership.service.MembershipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for the FirstClub Membership system.
 *
 * URL structure:
 *   /users              → user management
 *   /memberships/catalog → browse plans & tiers
 *   /memberships/subscribe → subscribe
 *   /memberships/{userId} → user-specific subscription operations
 *   /memberships/{userId}/tier → tier management
 *   /orders             → order event recording (simulate Kafka)
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Membership", description = "FirstClub Membership Program APIs")
public class MembershipController {

    private final MembershipService membershipService;

    // ──────────────── User ────────────────────────────────────────

    @PostMapping("/users")
    @Operation(summary = "Create a new user")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("User created", membershipService.createUser(request)));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(@PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.ok(membershipService.getUser(userId)));
    }

    // ──────────────── Catalog ─────────────────────────────────────

    @GetMapping("/memberships/catalog")
    @Operation(summary = "Browse all available membership plans and tier benefits")
    public ResponseEntity<ApiResponse<MembershipCatalogResponse>> getCatalog() {
        return ResponseEntity.ok(ApiResponse.ok(membershipService.getCatalog()));
    }

    // ──────────────── Subscribe ───────────────────────────────────

    @PostMapping("/memberships/subscribe")
    @Operation(summary = "Subscribe a user to a membership plan")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> subscribe(
            @Valid @RequestBody SubscribeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Subscription created", membershipService.subscribe(request)));
    }

    // ──────────────── Active Subscription ────────────────────────

    @GetMapping("/memberships/{userId}")
    @Operation(summary = "Get current active subscription for a user")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> getActiveSubscription(
            @PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.ok(membershipService.getActiveSubscription(userId)));
    }

    @GetMapping("/memberships/{userId}/history")
    @Operation(summary = "Get full subscription history for a user")
    public ResponseEntity<ApiResponse<List<SubscriptionResponse>>> getHistory(
            @PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.ok(membershipService.getSubscriptionHistory(userId)));
    }

    // ──────────────── Tier Change ─────────────────────────────────

    @PatchMapping("/memberships/{userId}/tier")
    @Operation(summary = "Upgrade or downgrade membership tier (plan stays unchanged)")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> changeTier(
            @PathVariable String userId,
            @Valid @RequestBody ChangeTierRequest request) {
        return ResponseEntity.ok(
            ApiResponse.ok("Tier updated", membershipService.changeTier(userId, request)));
    }

    // ──────────────── Cancel ──────────────────────────────────────

    @DeleteMapping("/memberships/{userId}")
    @Operation(summary = "Cancel the active subscription")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> cancel(
            @PathVariable String userId) {
        return ResponseEntity.ok(
            ApiResponse.ok("Subscription cancelled", membershipService.cancelSubscription(userId)));
    }

    // ──────────────── Order Events ────────────────────────────────

    @PostMapping("/orders")
    @Operation(summary = "Record an order event (simulates Kafka consumer for demo)",
               description = "In production, this would be triggered by an order-placed event from Kafka, not a direct API call.")
    public ResponseEntity<ApiResponse<Void>> recordOrder(
            @Valid @RequestBody RecordOrderRequest request) {
        membershipService.recordOrder(request);
        return ResponseEntity.ok(ApiResponse.ok("Order recorded for tier evaluation", null));
    }
}
