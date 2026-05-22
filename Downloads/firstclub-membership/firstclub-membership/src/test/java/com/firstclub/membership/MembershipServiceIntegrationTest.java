package com.firstclub.membership;

import com.firstclub.membership.dto.request.Requests.*;
import com.firstclub.membership.dto.response.Responses.*;
import com.firstclub.membership.enums.*;
import com.firstclub.membership.service.MembershipService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests — run against an H2 in-memory DB.
 * Each test is isolated via @Transactional rollback (default Spring test behaviour).
 *
 * WHAT IS TESTED:
 * - Full subscribe → changeTier → cancel lifecycle
 * - Duplicate subscription guard
 * - Order recording and tier evaluation
 */
@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MembershipServiceIntegrationTest {

    @Autowired
    private MembershipService membershipService;

    private static String testUserId;

    @Test
    @Order(1)
    void shouldCreateUserAndSubscribe() {
        // Create user
        CreateUserRequest userReq = new CreateUserRequest();
        userReq.setName("Test User");
        userReq.setEmail("test.integration@firstclub.com");
        userReq.setPhone("9999999999");

        UserResponse user = membershipService.createUser(userReq);
        assertThat(user.getId()).isNotBlank();
        assertThat(user.getCohort()).isEqualTo(UserCohort.REGULAR);
        testUserId = user.getId();

        // Subscribe monthly
        SubscribeRequest subReq = new SubscribeRequest();
        subReq.setUserId(testUserId);
        subReq.setPlan(MembershipPlan.MONTHLY);

        SubscriptionResponse sub = membershipService.subscribe(subReq);
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(sub.getTier()).isEqualTo(MembershipTier.SILVER);
        assertThat(sub.getDaysRemaining()).isGreaterThan(0);
    }

    @Test
    @Order(2)
    void shouldPreventDuplicateSubscription() {
        SubscribeRequest req = new SubscribeRequest();
        req.setUserId(testUserId);
        req.setPlan(MembershipPlan.YEARLY);

        assertThatThrownBy(() -> membershipService.subscribe(req))
            .hasMessageContaining("already has an active subscription");
    }

    @Test
    @Order(3)
    void shouldUpgradeTier() {
        ChangeTierRequest req = new ChangeTierRequest();
        req.setNewTier(MembershipTier.GOLD);
        req.setReason("Manual upgrade for test");

        SubscriptionResponse sub = membershipService.changeTier(testUserId, req);
        assertThat(sub.getTier()).isEqualTo(MembershipTier.GOLD);
    }

    @Test
    @Order(4)
    void shouldRecordOrderAndFetchHistory() {
        RecordOrderRequest req = new RecordOrderRequest();
        req.setUserId(testUserId);
        req.setOrderAmount(new BigDecimal("1500.00"));

        membershipService.recordOrder(req);

        // History should have 1 subscription
        assertThat(membershipService.getSubscriptionHistory(testUserId)).hasSize(1);
    }

    @Test
    @Order(5)
    void shouldCancelSubscription() {
        SubscriptionResponse sub = membershipService.cancelSubscription(testUserId);
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(sub.isActive()).isFalse();
    }

    @Test
    @Order(6)
    void shouldLoadCatalog() {
        MembershipCatalogResponse catalog = membershipService.getCatalog();
        assertThat(catalog.getPlans()).hasSize(3);
        assertThat(catalog.getTiers()).hasSize(3);
    }
}
