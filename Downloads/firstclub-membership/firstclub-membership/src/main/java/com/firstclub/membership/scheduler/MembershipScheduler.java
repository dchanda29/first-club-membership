package com.firstclub.membership.scheduler;

import com.firstclub.membership.dto.response.Responses.TierEvaluationResult;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.service.TierEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Nightly scheduled jobs for the membership system.
 *
 * JOB 1 — Expire Subscriptions (00:00):
 *   Marks ACTIVE subscriptions past their end_date as EXPIRED.
 *   Uses a single bulk UPDATE query (efficient, no N+1).
 *
 * JOB 2 — Tier Evaluation (00:05):
 *   Re-evaluates each active subscriber's tier based on the month's
 *   order activity. Runs 5 minutes after expiry so expired subscriptions
 *   are already excluded.
 *
 * CONCURRENCY NOTES:
 * - Both jobs are @Async (runs on membershipTaskExecutor thread pool),
 *   freeing the scheduler thread immediately.
 * - Each subscription's evaluation is in its own transaction (in TierEvaluationServiceImpl),
 *   so one failure doesn't roll back the entire batch.
 * - In a clustered deployment (multiple pods), use ShedLock or Quartz to ensure
 *   only one node runs the job at a time. (@SchedulerLock annotation from ShedLock
 *   would be added here.)
 *
 * CRON FORMAT: seconds minutes hours day-of-month month day-of-week
 * Config key: membership.tier-evaluation.cron (overridable per env)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MembershipScheduler {

    private final SubscriptionRepository subscriptionRepository;
    private final TierEvaluationService tierEvaluationService;

    @Scheduled(cron = "0 0 0 * * *")   // Midnight
    @Async("membershipTaskExecutor")
    @Transactional
    public void expireSubscriptions() {
        log.info("[Scheduler] Starting subscription expiry job");
        int count = subscriptionRepository.markExpiredSubscriptions(LocalDate.now());
        log.info("[Scheduler] Expired {} subscriptions", count);
    }

    @Scheduled(cron = "0 5 0 * * *")   // 00:05 — after expiry job
    @Async("membershipTaskExecutor")
    public void evaluateTiers() {
        log.info("[Scheduler] Starting nightly tier evaluation");
        List<TierEvaluationResult> results = tierEvaluationService.runBulkEvaluation();
        long changed = results.stream().filter(TierEvaluationResult::isChanged).count();
        log.info("[Scheduler] Tier evaluation complete. Total={}, Changed={}", results.size(), changed);
    }
}
