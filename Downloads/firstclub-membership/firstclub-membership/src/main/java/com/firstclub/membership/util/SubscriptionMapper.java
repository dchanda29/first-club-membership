package com.firstclub.membership.util;

import com.firstclub.membership.dto.response.Responses.*;
import com.firstclub.membership.entity.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Manual mapper instead of MapStruct for clarity.
 *
 * WHY NOT MapStruct here: The mapping logic involves computed fields
 * (daysRemaining, active) that are cleaner to express explicitly.
 * MapStruct is great for pure field-to-field mapping but adds
 * annotation complexity for derived fields.
 *
 * In a larger project with 20+ entities, MapStruct would be preferred
 * to reduce boilerplate.
 */
@Component
public class SubscriptionMapper {

    public SubscriptionResponse toSubscriptionResponse(Subscription s) {
        int daysRemaining = (int) ChronoUnit.DAYS.between(LocalDate.now(), s.getEndDate());
        return SubscriptionResponse.builder()
            .id(s.getId())
            .userId(s.getUser().getId())
            .userName(s.getUser().getName())
            .plan(s.getPlan())
            .tier(s.getTier())
            .status(s.getStatus())
            .startDate(s.getStartDate())
            .endDate(s.getEndDate())
            .amountPaid(s.getAmountPaid())
            .daysRemaining(Math.max(0, daysRemaining))
            .active(s.isActive())
            .tierChangeReason(s.getTierChangeReason())
            .createdAt(s.getCreatedAt())
            .build();
    }

    public UserResponse toUserResponse(User u) {
        return UserResponse.builder()
            .id(u.getId())
            .name(u.getName())
            .email(u.getEmail())
            .phone(u.getPhone())
            .cohort(u.getCohort())
            .createdAt(u.getCreatedAt())
            .build();
    }

    public TierResponse toTierResponse(TierConfig cfg) {
        return TierResponse.builder()
            .tier(cfg.getTier())
            .discountPercent(cfg.getDiscountPercent())
            .freeDeliveryThreshold(cfg.getFreeDeliveryThreshold())
            .prioritySupport(cfg.getPrioritySupport())
            .exclusiveDealsAccess(cfg.getExclusiveDealsAccess())
            .earlySaleAccess(cfg.getEarlySaleAccess())
            .minOrders(cfg.getMinOrders())
            .minMonthlySpend(cfg.getMinMonthlySpend())
            .build();
    }
}
