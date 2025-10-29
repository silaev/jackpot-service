package com.silaev.jackpot.repository;

import com.silaev.jackpot.entity.JackpotContributionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JackpotContributionRepository
    extends JpaRepository<JackpotContributionEntity, Long> {}
