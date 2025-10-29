package com.silaev.jackpot.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.silaev.jackpot.converter.JackpotRewardEntityToJackpotRewardResponseConverter;
import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.BetStatus;
import com.silaev.jackpot.entity.FixedContributionJackpotEntity;
import com.silaev.jackpot.entity.JackpotBaseEntity;
import com.silaev.jackpot.entity.JackpotContributionType;
import com.silaev.jackpot.entity.JackpotRewardEntity;
import com.silaev.jackpot.entity.VariableContributionJackpotEntity;
import com.silaev.jackpot.exception.JackpotRewordNotFoundException;
import com.silaev.jackpot.exception.NotFoundException;
import com.silaev.jackpot.repository.BetRepository;
import com.silaev.jackpot.repository.JackpotContributionRepository;
import com.silaev.jackpot.repository.JackpotRepository;
import com.silaev.jackpot.repository.JackpotRewardRepository;
import com.silaev.jackpot.response.JackpotRewardResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JackpotServiceTest {

  @Mock private JackpotRepository jackpotRepository;
  @Mock private BetRepository betRepository;
  @Mock private JackpotContributionRepository jackpotContributionRepository;
  @Mock private JackpotRewardRepository jackpotRewardRepository;

  @Mock
  private JackpotRewardEntityToJackpotRewardResponseConverter toJackpotRewardResponseConverter;

  @Mock private JackpotCalculatorService<FixedContributionJackpotEntity> fixedCalculator;
  @Mock private JackpotCalculatorService<VariableContributionJackpotEntity> variableCalculator;

  private JackpotService jackpotService;

  private FixedContributionJackpotEntity fixedJackpot;
  private BetEntity betWon;
  private BetEntity betLost;

  @BeforeEach
  void setUp() {
    when(fixedCalculator.type()).thenReturn(JackpotContributionType.FIXED);
    when(variableCalculator.type()).thenReturn(JackpotContributionType.VARIABLE);
    jackpotService =
        new JackpotService(
            jackpotRepository,
            betRepository,
            jackpotContributionRepository,
            jackpotRewardRepository,
            toJackpotRewardResponseConverter,
            List.of(fixedCalculator, variableCalculator));

    fixedJackpot =
        FixedContributionJackpotEntity.builder()
            .id(1L)
            .initialPool(BigDecimal.valueOf(100))
            .currentPool(BigDecimal.valueOf(100))
            .contributionPercent(BigDecimal.valueOf(10))
            .build();

    betWon =
        BetEntity.builder()
            .id(1L)
            .externalId(UUID.randomUUID())
            .userId(UUID.randomUUID())
            .jackpot(fixedJackpot)
            .stakeAmount(BigDecimal.TEN)
            .status(BetStatus.SUBMITTED)
            .build();

    betLost =
        BetEntity.builder()
            .id(2L)
            .externalId(UUID.randomUUID())
            .userId(UUID.randomUUID())
            .jackpot(fixedJackpot)
            .stakeAmount(BigDecimal.TEN)
            .status(BetStatus.LOST)
            .build();
  }

  // --- processBatch behavior tests ---

  @Test
  @DisplayName("Should correctly process batch with win and loss")
  void shouldProcessBatchWinAndLoss() {
    // GIVEN
    when(fixedCalculator.calculateContribution(fixedJackpot, betWon.getStakeAmount()))
        .thenReturn(BigDecimal.valueOf(10));
    when(fixedCalculator.calculateContribution(fixedJackpot, betLost.getStakeAmount()))
        .thenReturn(BigDecimal.valueOf(10));
    when(fixedCalculator.evaluateWin(fixedJackpot)).thenReturn(true, false);

    // WHEN
    var betProcessingStats = jackpotService.processBatch(List.of(betWon, betLost));

    // THEN
    assertThat(betProcessingStats.getLostNum()).isEqualTo(1);
    assertThat(betProcessingStats.getWonNum()).isEqualTo(1);
  }

  @Test
  @DisplayName("Should throw NotFoundException if bet not found")
  void shouldThrowIfBetNotFound() {
    UUID randomId = UUID.randomUUID();
    when(betRepository.findByExternalId(randomId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> jackpotService.getReward(randomId))
        .isInstanceOf(NotFoundException.class)
        .hasMessageContaining("Bet has not been found");
  }

  @Test
  @DisplayName("Should throw NoLackException if bet lost")
  void shouldThrowIfBetLost() {
    when(betRepository.findByExternalId(betLost.getExternalId())).thenReturn(Optional.of(betLost));

    assertThatThrownBy(() -> jackpotService.getReward(betLost.getExternalId()))
        .isInstanceOf(JackpotRewordNotFoundException.class)
        .hasMessageContaining("JackpotReward has not been found by betId");
  }

  @Test
  @DisplayName("Should return reward response for won bet")
  void shouldReturnRewardForWonBet() {
    JackpotRewardEntity rewardEntity =
        JackpotRewardEntity.builder()
            .betId(betWon.getId())
            .jackpotRewardAmount(BigDecimal.valueOf(110))
            .build();
    when(betRepository.findByExternalId(betWon.getExternalId()))
        .thenReturn(Optional.of(betWon.won()));
    when(jackpotRewardRepository.findByBetId(betWon.getId())).thenReturn(Optional.of(rewardEntity));
    when(toJackpotRewardResponseConverter.convert(rewardEntity, betWon.getExternalId()))
        .thenReturn(
            JackpotRewardResponse.builder()
                .betId(betWon.getExternalId())
                .jackpotRewardAmount(BigDecimal.valueOf(110))
                .build());

    JackpotRewardResponse response = jackpotService.getReward(betWon.getExternalId());

    assertThat(response.getJackpotRewardAmount()).isEqualByComparingTo("110");
    assertThat(response.getBetId()).isEqualTo(betWon.getExternalId());
  }

  @Test
  @DisplayName("Should throw NotFoundException if jackpot not found by ID")
  void shouldThrowIfJackpotNotFound() {
    when(jackpotRepository.findById(999L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> jackpotService.getById(999L))
        .isInstanceOf(NotFoundException.class)
        .hasMessageContaining("Jackpot with id");
  }

  @Test
  @DisplayName("Should return jackpot by ID")
  void shouldReturnJackpotById() {
    when(jackpotRepository.findById(fixedJackpot.getId())).thenReturn(Optional.of(fixedJackpot));
    JackpotBaseEntity jackpot = jackpotService.getById(fixedJackpot.getId());
    assertThat(jackpot).isSameAs(fixedJackpot);
  }
}
