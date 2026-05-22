package com.firstclub.membership.repository;

import com.firstclub.membership.entity.TierConfig;
import com.firstclub.membership.enums.MembershipTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TierConfigRepository extends JpaRepository<TierConfig, MembershipTier> {
}
