package com.silaev.jackpot.service;

import com.silaev.jackpot.entity.JackpotBaseEntity;
import com.silaev.jackpot.entity.JackpotContributionType;
import java.math.BigDecimal;

public interface JackpotCalculatorService<T extends JackpotBaseEntity> {
  BigDecimal calculateContribution(T entity, BigDecimal stake);

  boolean evaluateWin(T entity);

  JackpotContributionType type();
}
