package com.silaev.jackpot.entity;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.silaev.jackpot.service.JackpotFixedCalculatorService;
import java.math.BigDecimal;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JackpotFixedCalculatorServiceTest {

  private JackpotFixedCalculatorService calculator;
  private FixedContributionJackpotEntity jackpot;
  private Random random;

  @BeforeEach
  void setUp() {
    random = mock(Random.class);
    calculator = new JackpotFixedCalculatorService(random);

    jackpot = new FixedContributionJackpotEntity();
    jackpot.setContributionPercent(BigDecimal.valueOf(5.0));
    jackpot.setRewardChancePercent(BigDecimal.valueOf(10.0));
  }

  @Test
  @DisplayName("Should correctly calculate contribution as stake * percent / 100")
  void shouldCalculateContribution() {
    BigDecimal stake = new BigDecimal("100.00");
    BigDecimal contribution = calculator.calculateContribution(jackpot, stake);

    assertThat(contribution).isEqualByComparingTo(new BigDecimal("5.00"));
  }

  @Test
  @DisplayName("Should apply rounding to 2 decimal places")
  void shouldRoundContribution() {
    jackpot.setContributionPercent(new BigDecimal("12.3456"));
    BigDecimal stake = new BigDecimal("123.45");

    BigDecimal contribution = calculator.calculateContribution(jackpot, stake);

    assertThat(contribution).isEqualByComparingTo(new BigDecimal("15.24"));
  }

  @Test
  @DisplayName("Should evaluate win deterministically when random < chance")
  void shouldWinWhenRandomBelowChance() {
    when(random.nextDouble()).thenReturn(0.05); // 0.05 < 0.10 → win

    boolean win = calculator.evaluateWin(jackpot);

    assertThat(win).isTrue();
  }

  @Test
  @DisplayName("Should lose when random >= chance")
  void shouldLoseWhenRandomAboveChance() {
    when(random.nextDouble()).thenReturn(0.15); // 0.15 > 0.10 → lose

    boolean win = calculator.evaluateWin(jackpot);

    assertThat(win).isFalse();
  }

  @Test
  @DisplayName("Should return false if rewardChancePercent is 0")
  void shouldReturnFalseWhenChanceZero() {
    jackpot.setRewardChancePercent(BigDecimal.ZERO);
    when(random.nextDouble()).thenReturn(0.0);

    boolean win = calculator.evaluateWin(jackpot);

    assertThat(win).isFalse();
  }

  @Test
  @DisplayName("Should return true if rewardChancePercent is 100")
  void shouldReturnTrueWhenChance100() {
    jackpot.setRewardChancePercent(BigDecimal.valueOf(100));
    when(random.nextDouble()).thenReturn(0.9999);

    boolean win = calculator.evaluateWin(jackpot);

    assertThat(win).isTrue();
  }

  @Test
  @DisplayName("Should throw if stake is null")
  void shouldThrowOnNullStake() {
    assertThatThrownBy(() -> calculator.calculateContribution(jackpot, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Stake");
  }

  @Test
  @DisplayName("Should throw if contributionPercent is null")
  void shouldThrowOnNullContributionPercent() {
    jackpot.setContributionPercent(null);
    assertThatThrownBy(() -> calculator.calculateContribution(jackpot, BigDecimal.TEN))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("contributionPercent");
  }

  @Test
  @DisplayName("Should throw if rewardChancePercent is null")
  void shouldThrowOnNullRewardChancePercent() {
    jackpot.setRewardChancePercent(null);
    assertThatThrownBy(() -> calculator.evaluateWin(jackpot))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Reward chance");
  }
}
