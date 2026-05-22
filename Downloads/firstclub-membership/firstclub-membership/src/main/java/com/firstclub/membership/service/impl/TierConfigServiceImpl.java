package com.firstclub.membership.service.impl;

import com.firstclub.membership.entity.TierConfig;
import com.firstclub.membership.enums.MembershipTier;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.TierConfigRepository;
import com.firstclub.membership.service.TierConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * TierConfig service with Caffeine caching.
 *
 * WHY CACHE HERE:
 * - TierConfig is read on every order evaluation and API request.
 * - It changes very infrequently (business decision, not user action).
 * - Caching reduces DB load from O(requests) to O(cache-misses).
 *
 * CACHE INVALIDATION:
 * - @CacheEvict on updateConfig ensures stale configs are never served.
 * - allEntries=true on the list cache evicts all keys (since the list
 *   key is different from individual tier keys).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TierConfigServiceImpl implements TierConfigService {

    private final TierConfigRepository tierConfigRepository;

    @Override
    @Cacheable(value = "tierConfigs", key = "'all'")
    @Transactional(readOnly = true)
    public List<TierConfig> getAllConfigs() {
        return tierConfigRepository.findAll();
    }

    @Override
    @Cacheable(value = "tierConfigs", key = "#tier.name()")
    @Transactional(readOnly = true)
    public TierConfig getConfig(MembershipTier tier) {
        return tierConfigRepository.findById(tier)
            .orElseThrow(() -> new ResourceNotFoundException("TierConfig not found for: " + tier));
    }

    @Override
    @CacheEvict(value = "tierConfigs", allEntries = true)
    @Transactional
    public TierConfig updateConfig(MembershipTier tier, TierConfig updated) {
        TierConfig existing = getConfig(tier);
        existing.setMinOrders(updated.getMinOrders());
        existing.setMinMonthlySpend(updated.getMinMonthlySpend());
        existing.setDiscountPercent(updated.getDiscountPercent());
        existing.setFreeDeliveryThreshold(updated.getFreeDeliveryThreshold());
        existing.setPrioritySupport(updated.getPrioritySupport());
        existing.setExclusiveDealsAccess(updated.getExclusiveDealsAccess());
        existing.setEarlySaleAccess(updated.getEarlySaleAccess());
        TierConfig saved = tierConfigRepository.save(existing);
        log.info("Updated TierConfig for tier={}", tier);
        return saved;
    }
}
