package com.firstclub.membership.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * Central Spring configuration.
 *
 * CONCURRENCY DESIGN:
 * - @EnableScheduling: activates the nightly tier-evaluation cron job.
 * - @EnableAsync: lets the tier scheduler run in a dedicated thread pool
 *   instead of blocking the scheduler thread, preventing scheduler starvation
 *   if evaluation takes > 1 scheduling period.
 * - ThreadPoolTaskExecutor: bounded pool (core=5, max=20) prevents OOM
 *   from unbounded thread creation. Queue capacity=100 provides back-pressure.
 */
@Configuration
@EnableCaching
@EnableScheduling
@EnableAsync
public class AppConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(500)
            .expireAfterWrite(10, TimeUnit.MINUTES));
        return cacheManager;
    }

    @Bean(name = "membershipTaskExecutor")
    public Executor membershipTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("membership-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
