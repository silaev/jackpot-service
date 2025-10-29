package com.silaev.jackpot.service;

import com.silaev.jackpot.entity.FixedContributionJackpotEntity;
import com.silaev.jackpot.entity.JackpotContributionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.Objects;
import java.util.Random;
import org.springframework.stereotype.Service;

@Service
public class JackpotFixedCalculatorService
    implements JackpotCalculatorService<FixedContributionJackpotEntity> {

  private final Random random;

  public JackpotFixedCalculatorService(Random random) {
    this.random = Objects.requireNonNull(random);
  }

  public JackpotFixedCalculatorService() {
    this.random = new SecureRandom();
  }

  @Override
  public BigDecimal calculateContribution(FixedContributionJackpotEntity entity, BigDecimal stake) {
    if (stake == null || entity.getContributionPercent() == null) {
      throw new IllegalArgumentException("Stake and contributionPercent must not be null");
    }
    return stake
        .multiply(entity.getContributionPercent())
        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
  }

  @Override
  public boolean evaluateWin(FixedContributionJackpotEntity entity) {
    if (entity.getRewardChancePercent() == null) {
      throw new IllegalArgumentException("Reward chance must not be null");
    }
    double roll = random.nextDouble();
    return roll < entity.getRewardChancePercent().doubleValue() / 100.0;
  }

  @Override
  public JackpotContributionType type() {
    return JackpotContributionType.FIXED;
  }
}
