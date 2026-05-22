package com.firstclub.membership.dto.request;

import com.firstclub.membership.enums.MembershipPlan;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.enums.UserCohort;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

// ─────────────────────────────────────────────────────────────
// Kept in one file for brevity. In a large team these would be
// split into separate files under dto/request/.
// ─────────────────────────────────────────────────────────────

public class Requests {

    @Data
    public static class CreateUserRequest {
        @NotBlank(message = "Name is required")
        private String name;

        @Email(message = "Valid email required")
        @NotBlank
        private String email;

        private String phone;
        private UserCohort cohort;
    }

    @Data
    public static class SubscribeRequest {
        @NotBlank(message = "userId is required")
        private String userId;

        @NotNull(message = "plan is required")
        private MembershipPlan plan;

        /** Tier is optional at subscribe time; defaults to SILVER */
        private MembershipTier tier;
    }

    @Data
    public static class ChangeTierRequest {
        @NotNull(message = "newTier is required")
        private MembershipTier newTier;

        private String reason;
    }

    @Data
    public static class RecordOrderRequest {
        @NotBlank(message = "userId is required")
        private String userId;

        @NotNull
        @DecimalMin(value = "0.01", message = "Order amount must be positive")
        private BigDecimal orderAmount;
    }
}
