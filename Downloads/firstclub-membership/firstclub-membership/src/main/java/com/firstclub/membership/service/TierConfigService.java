package com.firstclub.membership.service;

import com.firstclub.membership.entity.TierConfig;
import com.firstclub.membership.enums.MembershipTier;

import java.util.List;

public interface TierConfigService {

    List<TierConfig> getAllConfigs();

    TierConfig getConfig(MembershipTier tier);

    TierConfig updateConfig(MembershipTier tier, TierConfig updated);
}
