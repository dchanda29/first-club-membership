package com.firstclub.membership.dto.response;

import com.firstclub.membership.enums.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// ─────────────────────────────────────────────────────────────
// Response DTOs — what the API returns to clients.
// Never expose entity objects directly (encapsulation + versioning).
// ─────────────────────────────────────────────────────────────

public class Responses {

    @Data @Builder
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;

        public static <T> ApiResponse<T> ok(T data) {
            return ApiResponse.<T>builder().success(true).data(data).build();
        }
        public static <T> ApiResponse<T> ok(String message, T data) {
            return ApiResponse.<T>builder().success(true).message(message).data(data).build();
        }
        public static <T> ApiResponse<T> error(String message) {
            return ApiResponse.<T>builder().success(false).message(message).build();
        }
    }

    @Data @Builder
    public static class UserResponse {
        private String id;
        private String name;
        private String email;
        private String phone;
        private UserCohort cohort;
        private LocalDateTime createdAt;
    }

    @Data @Builder
    public static class SubscriptionResponse {
        private Long id;
        private String userId;
        private String userName;
        private MembershipPlan plan;
        private MembershipTier tier;
        private SubscriptionStatus status;
        private LocalDate startDate;
        private LocalDate endDate;
        private BigDecimal amountPaid;
        private int daysRemaining;
        private boolean active;
        private String tierChangeReason;
        private LocalDateTime createdAt;
    }

    @Data @Builder
    public static class PlanResponse {
        private MembershipPlan plan;
        private BigDecimal price;
        private int durationDays;
        private String description;
    }

    @Data @Builder
    public static class TierResponse {
        private MembershipTier tier;
        private int discountPercent;
        private BigDecimal freeDeliveryThreshold;
        private boolean prioritySupport;
        private boolean exclusiveDealsAccess;
        private boolean earlySaleAccess;
        private int minOrders;
        private BigDecimal minMonthlySpend;
    }

    @Data @Builder
    public static class MembershipCatalogResponse {
        private List<PlanResponse> plans;
        private List<TierResponse> tiers;
    }

    @Data @Builder
    public static class TierEvaluationResult {
        private String userId;
        private MembershipTier previousTier;
        private MembershipTier newTier;
        private String reason;
        private boolean changed;
    }
}
