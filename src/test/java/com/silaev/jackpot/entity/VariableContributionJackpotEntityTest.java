package com.silaev.jackpot.entity;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.silaev.jackpot.service.JackpotVariableCalculatorService;
import java.math.BigDecimal;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VariableContributionJackpotEntityTest {
  private JackpotVariableCalculatorService calculator;
  private VariableContributionJackpotEntity jackpot;
  private Random random;

  @BeforeEach
  void setUp() {
    random = mock(Random.class);
    calculator = new JackpotVariableCalculatorService(random);

    jackpot = new VariableContributionJackpotEntity();
    jackpot.setInitialPool(new BigDecimal("1000"));
    jackpot.setCurrentPool(new BigDecimal("1000"));
    jackpot.setBaseContributionPercent(new BigDecimal("10")); // 10%
    jackpot.setDecayFactor(new BigDecimal("0.5"));
    jackpot.setBaseRewardChancePercent(new BigDecimal("20")); // 20%
    jackpot.setMaxPool(new BigDecimal("2000"));
  }

  // --- calculateContribution() tests ---

  @Test
  @DisplayName("Normal contribution calculation")
  void shouldCalculateContributionNormally() {
    BigDecimal stake = new BigDecimal("100");
    BigDecimal contribution = calculator.calculateContribution(jackpot, stake);
    assertThat(contribution).isEqualByComparingTo("10.00");
  }

  @Test
  @DisplayName("Zero or negative current pool returns stake * base percent")
  void shouldHandleZeroOrNegativePool() {
    jackpot.setCurrentPool(BigDecimal.ZERO);
    BigDecimal stake = new BigDecimal("200");
    BigDecimal result = calculator.calculateContribution(jackpot, stake);
    assertThat(result).isEqualByComparingTo("20.00");
  }

  @Test
  @DisplayName("Contribution decreases as current pool increases (decay)")
  void shouldDecreaseContributionAsPoolIncreases() {
    BigDecimal stake = new BigDecimal("100");

    jackpot.setCurrentPool(new BigDecimal("500")); // smaller pool → higher contribution
    BigDecimal lowPoolContribution = calculator.calculateContribution(jackpot, stake);

    jackpot.setCurrentPool(new BigDecimal("2000")); // larger pool → lower contribution
    BigDecimal highPoolContribution = calculator.calculateContribution(jackpot, stake);

    assertThat(lowPoolContribution).isGreaterThan(highPoolContribution);
  }

  @Test
  @DisplayName("Contribution capped at base percent")
  void shouldCapContributionAtBasePercent() {
    jackpot.setCurrentPool(new BigDecimal("1"));
    BigDecimal stake = new BigDecimal("100");
    BigDecimal contribution = calculator.calculateContribution(jackpot, stake);
    assertThat(contribution).isEqualByComparingTo("10.00");
  }

  @Test
  @DisplayName("Zero stake returns zero contribution")
  void shouldReturnZeroForZeroStake() {
    BigDecimal contribution = calculator.calculateContribution(jackpot, BigDecimal.ZERO);
    assertThat(contribution).isEqualByComparingTo(BigDecimal.ZERO);
  }

  @Test
  @DisplayName("Very high stake with rounding")
  void shouldRoundContribution() {
    jackpot.setCurrentPool(new BigDecimal("1000"));
    BigDecimal stake = new BigDecimal("12345.678");
    BigDecimal contribution = calculator.calculateContribution(jackpot, stake);
    assertThat(contribution.scale()).isEqualTo(2);
  }

  // --- evaluateWin() tests ---

  @Test
  @DisplayName("Win when roll below effective chance")
  void shouldWinWhenBelowChance() {
    jackpot.setCurrentPool(new BigDecimal("1000")); // 50% of maxPool
    when(random.nextDouble()).thenReturn(0.05); // below effective chance
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isTrue();
  }

  @Test
  @DisplayName("Lose when roll above effective chance")
  void shouldLoseWhenAboveChance() {
    jackpot.setCurrentPool(new BigDecimal("1000"));
    when(random.nextDouble()).thenReturn(0.5); // above effective chance
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isFalse();
  }

  @Test
  @DisplayName("Always win at max pool")
  void shouldAlwaysWinAtMaxPool() {
    jackpot.setCurrentPool(new BigDecimal("2000"));
    when(random.nextDouble()).thenReturn(0.99);
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isTrue();
  }

  @Test
  @DisplayName("Chance grows with pool size")
  void shouldIncreaseChanceAsPoolGrows() {
    when(random.nextDouble()).thenReturn(0.1);

    jackpot.setCurrentPool(new BigDecimal("200"));
    boolean lowPoolWin = calculator.evaluateWin(jackpot);

    jackpot.setCurrentPool(new BigDecimal("1800"));
    boolean highPoolWin = calculator.evaluateWin(jackpot);

    assertThat(lowPoolWin).isFalse();
    assertThat(highPoolWin).isTrue();
  }

  @Test
  @DisplayName("Base reward chance 0% → always lose unless at max pool")
  void shouldLoseWithZeroBaseChance() {
    jackpot.setBaseRewardChancePercent(BigDecimal.ZERO);
    jackpot.setCurrentPool(new BigDecimal("1000"));
    when(random.nextDouble()).thenReturn(0.0);
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isFalse();
  }

  @Test
  @DisplayName("Base reward chance 100% → effective chance = currentPool / maxPool")
  void shouldComputeEffectiveChanceProportionally() {
    jackpot.setBaseRewardChancePercent(new BigDecimal("100"));
    jackpot.setCurrentPool(new BigDecimal("1000")); // 50% of max
    when(random.nextDouble()).thenReturn(0.4); // < 0.5 → win
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isTrue();
  }

  @Test
  @DisplayName("Win evaluation at boundary: just below max pool")
  void shouldEvaluateWinAtBoundary() {
    jackpot.setCurrentPool(jackpot.getMaxPool().subtract(BigDecimal.ONE));
    when(random.nextDouble()).thenReturn(0.0); // should win if chance > 0
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isTrue();
  }

  @Test
  @DisplayName("Base reward 100% → should win only at max pool")
  void shouldWinOnlyAtMaxPoolWith100PercentBaseChance() {
    jackpot.setBaseRewardChancePercent(new BigDecimal("100"));
    jackpot.setCurrentPool(new BigDecimal("1000")); // below max
    when(random.nextDouble()).thenReturn(0.99);
    boolean win = calculator.evaluateWin(jackpot);
    assertThat(win).isFalse(); // expected, because effectiveChance = 0.5 < 1
  }

  @Test
  @DisplayName("Reset jackpot to initial pool after reward")
  void shouldResetJackpotAfterWin() {
    jackpot.setCurrentPool(new BigDecimal("2000"));
    when(random.nextDouble()).thenReturn(0.0);
    boolean win = calculator.evaluateWin(jackpot);
    if (win) jackpot.reset();
    assertThat(jackpot.getCurrentPool()).isEqualByComparingTo(jackpot.getInitialPool());
  }
}
