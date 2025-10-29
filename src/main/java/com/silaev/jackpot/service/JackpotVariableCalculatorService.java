package com.silaev.jackpot.service;

import com.silaev.jackpot.entity.JackpotContributionType;
import com.silaev.jackpot.entity.VariableContributionJackpotEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.Objects;
import java.util.Random;
import org.springframework.stereotype.Service;

@Service
public class JackpotVariableCalculatorService
    implements JackpotCalculatorService<VariableContributionJackpotEntity> {

  private final Random random;

  public JackpotVariableCalculatorService(Random random) {
    this.random = Objects.requireNonNull(random);
  }

  public JackpotVariableCalculatorService() {
    this.random = new SecureRandom();
  }

  @Override
  public BigDecimal calculateContribution(
      VariableContributionJackpotEntity entity, BigDecimal stake) {
    BigDecimal current = entity.getCurrentPool();
    if (current.compareTo(BigDecimal.ZERO) <= 0) {
      return stake
          .multiply(entity.getBaseContributionPercent())
          .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    BigDecimal ratio = entity.getInitialPool().divide(current, 8, RoundingMode.HALF_UP);
    double val = Math.pow(ratio.doubleValue(), entity.getDecayFactor().doubleValue());
    BigDecimal percent = entity.getBaseContributionPercent().multiply(BigDecimal.valueOf(val));
    percent = percent.max(BigDecimal.ZERO).min(entity.getBaseContributionPercent());

    return stake.multiply(percent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
  }

  @Override
  public boolean evaluateWin(VariableContributionJackpotEntity entity) {
    BigDecimal current = entity.getCurrentPool();

    // Always win at or above max pool
    if (current.compareTo(entity.getMaxPool()) >= 0) {
      return true;
    }

    // Fraction of current pool to max
    BigDecimal factor = current.divide(entity.getMaxPool(), 8, RoundingMode.HALF_UP);

    // Base chance as percentage (e.g. 20 → 0.2)
    BigDecimal baseChanceFraction =
        entity
            .getBaseRewardChancePercent()
            .divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);

    // Effective chance grows proportionally with current pool (not linear to 100%)
    BigDecimal effectiveChance =
        baseChanceFraction.multiply(factor).min(BigDecimal.ONE); // cap at 100%

    double roll = random.nextDouble();
    return roll < effectiveChance.doubleValue();
  }

  @Override
  public JackpotContributionType type() {
    return JackpotContributionType.VARIABLE;
  }
}
