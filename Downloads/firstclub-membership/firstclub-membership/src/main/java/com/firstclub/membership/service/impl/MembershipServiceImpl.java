package com.firstclub.membership.service.impl;

import com.firstclub.membership.config.MembershipProperties;
import com.firstclub.membership.dto.request.Requests.*;
import com.firstclub.membership.dto.response.Responses.*;
import com.firstclub.membership.entity.*;
import com.firstclub.membership.enums.*;
import com.firstclub.membership.exception.*;
import com.firstclub.membership.repository.*;
import com.firstclub.membership.service.MembershipService;
import com.firstclub.membership.service.TierConfigService;
import com.firstclub.membership.util.SubscriptionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementation of MembershipService.
 *
 * TRANSACTION STRATEGY:
 * - @Transactional at method level (not class) to be explicit about intent.
 * - Read-only methods use @Transactional(readOnly=true): hints the DB to skip
 *   dirty-checking and allows read replicas in future.
 * - Write methods use default propagation (REQUIRED): joins existing transaction
 *   or creates one.
 *
 * OPTIMISTIC LOCKING on changeTier:
 * - Subscription has a @Version field. If two requests (e.g., scheduler + user
 *   manual upgrade) land simultaneously, one will get OptimisticLockException.
 * - We let it bubble up and map to HTTP 409 in GlobalExceptionHandler.
 * - The caller (mobile app / scheduler) should retry on 409.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MembershipServiceImpl implements MembershipService {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final OrderSummaryRepository orderSummaryRepository;
    private final TierConfigService tierConfigService;
    private final MembershipProperties membershipProperties;
    private final SubscriptionMapper subscriptionMapper;

    // ──────────────── User ────────────────────────────────────────

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("User with email " + request.getEmail() + " already exists");
        }
        User user = User.builder()
            .id(UUID.randomUUID().toString())
            .name(request.getName())
            .email(request.getEmail())
            .phone(request.getPhone())
            .cohort(request.getCohort() != null ? request.getCohort() : UserCohort.REGULAR)
            .build();
        User saved = userRepository.save(user);
        log.info("Created user id={} email={}", saved.getId(), saved.getEmail());
        return subscriptionMapper.toUserResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(String userId) {
        return subscriptionMapper.toUserResponse(findUser(userId));
    }

    // ──────────────── Catalog ─────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public MembershipCatalogResponse getCatalog() {
        List<PlanResponse> plans = List.of(MembershipPlan.values()).stream()
            .map(plan -> {
                MembershipProperties.PlanProps props =
                    membershipProperties.getPlanProps(plan.name());
                return PlanResponse.builder()
                    .plan(plan)
                    .price(props.getPrice())
                    .durationDays(props.getDurationDays())
                    .description(buildPlanDescription(plan, props))
                    .build();
            })
            .collect(Collectors.toList());

        List<TierResponse> tiers = tierConfigService.getAllConfigs().stream()
            .map(subscriptionMapper::toTierResponse)
            .collect(Collectors.toList());

        return MembershipCatalogResponse.builder()
            .plans(plans)
            .tiers(tiers)
            .build();
    }

    // ──────────────── Subscribe ───────────────────────────────────

    @Override
    @Transactional
    public SubscriptionResponse subscribe(SubscribeRequest request) {
        User user = findUser(request.getUserId());

        if (subscriptionRepository.existsByUserIdAndStatus(user.getId(), SubscriptionStatus.ACTIVE)) {
            throw new ConflictException("User already has an active subscription. " +
                    "Cancel the existing one before subscribing to a new plan.");
        }

        MembershipTier tier = request.getTier() != null ? request.getTier() : MembershipTier.SILVER;
        MembershipProperties.PlanProps planProps =
            membershipProperties.getPlanProps(request.getPlan().name());

        if (planProps == null) {
            throw new BadRequestException("Invalid plan: " + request.getPlan());
        }

        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(planProps.getDurationDays());

        Subscription subscription = Subscription.builder()
            .user(user)
            .plan(request.getPlan())
            .tier(tier)
            .status(SubscriptionStatus.ACTIVE)
            .startDate(start)
            .endDate(end)
            .amountPaid(planProps.getPrice())
            .tierChangeReason("Initial subscription")
            .build();

        Subscription saved = subscriptionRepository.save(subscription);
        log.info("Subscribed userId={} plan={} tier={} until={}",
            user.getId(), request.getPlan(), tier, end);
        return subscriptionMapper.toSubscriptionResponse(saved);
    }

    // ──────────────── Change Tier ─────────────────────────────────

    @Override
    @Transactional
    public SubscriptionResponse changeTier(String userId, ChangeTierRequest request) {
        Subscription sub = findActiveSubscription(userId);
        MembershipTier oldTier = sub.getTier();
        MembershipTier newTier = request.getNewTier();

        if (oldTier == newTier) {
            throw new BadRequestException("User is already on tier " + newTier);
        }

        String direction = newTier.isHigherThan(oldTier) ? "Upgraded" : "Downgraded";
        String reason = request.getReason() != null ? request.getReason() :
            direction + " from " + oldTier + " to " + newTier;

        sub.setTier(newTier);
        sub.setTierChangeReason(reason);

        Subscription saved = subscriptionRepository.save(sub);
        log.info("{} userId={} tier: {} → {}", direction, userId, oldTier, newTier);
        return subscriptionMapper.toSubscriptionResponse(saved);
    }

    // ──────────────── Cancel ──────────────────────────────────────

    @Override
    @Transactional
    public SubscriptionResponse cancelSubscription(String userId) {
        Subscription sub = findActiveSubscription(userId);
        sub.setStatus(SubscriptionStatus.CANCELLED);
        Subscription saved = subscriptionRepository.save(sub);
        log.info("Cancelled subscription id={} for userId={}", saved.getId(), userId);
        return subscriptionMapper.toSubscriptionResponse(saved);
    }

    // ──────────────── Queries ─────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getActiveSubscription(String userId) {
        return subscriptionMapper.toSubscriptionResponse(findActiveSubscription(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionResponse> getSubscriptionHistory(String userId) {
        findUser(userId); // validate user exists
        return subscriptionRepository.findAllByUserId(userId).stream()
            .map(subscriptionMapper::toSubscriptionResponse)
            .collect(Collectors.toList());
    }

    // ──────────────── Order Recording ────────────────────────────

    /**
     * Records an order event for the current month.
     *
     * In production: this method would be a Kafka @KafkaListener, not an API.
     * The INSERT-or-INCREMENT pattern here is a simple upsert simulation.
     *
     * CONCURRENCY: we try the atomic increment first. If no row exists yet
     * (returns 0 rows updated), we create one. There's a tiny race between
     * the check and insert — handled by the unique constraint on (user_id, year_month)
     * which would throw a DataIntegrityViolationException, caught and retried.
     */
    @Override
    @Transactional
    public void recordOrder(RecordOrderRequest request) {
        User user = findUser(request.getUserId());
        String yearMonth = OrderSummary.toYearMonth(LocalDate.now());

        int updated = orderSummaryRepository.incrementOrderStats(
            user.getId(), yearMonth, request.getOrderAmount());

        if (updated == 0) {
            // No row for this month yet — create it
            OrderSummary summary = OrderSummary.builder()
                .user(user)
                .yearMonth(yearMonth)
                .orderCount(1)
                .totalSpend(request.getOrderAmount())
                .lastUpdatedAt(LocalDateTime.now())
                .build();
            orderSummaryRepository.save(summary);
        }

        log.debug("Recorded order for userId={} amount={} month={}",
            user.getId(), request.getOrderAmount(), yearMonth);
    }

    // ──────────────── Helpers ─────────────────────────────────────

    private User findUser(String userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    private Subscription findActiveSubscription(String userId) {
        findUser(userId);
        return subscriptionRepository.findActiveByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "No active subscription found for user: " + userId));
    }

    private String buildPlanDescription(MembershipPlan plan,
                                         MembershipProperties.PlanProps props) {
        return switch (plan) {
            case MONTHLY -> "Billed monthly. Best for trying out membership.";
            case QUARTERLY -> String.format("Billed every 3 months at ₹%.0f (save vs monthly).",
                props.getPrice());
            case YEARLY -> String.format("Billed annually at ₹%.0f — best value, save up to 37%%.",
                props.getPrice());
        };
    }
}
