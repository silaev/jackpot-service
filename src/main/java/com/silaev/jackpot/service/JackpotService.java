package com.silaev.jackpot.service;

import com.silaev.jackpot.converter.JackpotRewardEntityToJackpotRewardResponseConverter;
import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.JackpotBaseEntity;
import com.silaev.jackpot.entity.JackpotContributionEntity;
import com.silaev.jackpot.entity.JackpotContributionType;
import com.silaev.jackpot.entity.JackpotRewardEntity;
import com.silaev.jackpot.exception.BetNotFoundException;
import com.silaev.jackpot.exception.JackpotNotFoundException;
import com.silaev.jackpot.exception.JackpotRewordNotFoundException;
import com.silaev.jackpot.repository.BetRepository;
import com.silaev.jackpot.repository.JackpotContributionRepository;
import com.silaev.jackpot.repository.JackpotRepository;
import com.silaev.jackpot.repository.JackpotRewardRepository;
import com.silaev.jackpot.response.JackpotRewardResponse;
import jakarta.validation.constraints.NotNull;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class JackpotService {

  private final JackpotRepository jackpotRepository;
  private final BetRepository betRepository;
  private final JackpotContributionRepository jackpotContributionRepository;
  private final JackpotRewardRepository jackpotRewardRepository;
  private final JackpotRewardEntityToJackpotRewardResponseConverter
      toJackpotRewardResponseConverter;
  private final Map<JackpotContributionType, JackpotCalculatorService<?>> calculatorServices;

  public JackpotService(
      JackpotRepository jackpotRepository,
      BetRepository betRepository,
      JackpotContributionRepository jackpotContributionRepository,
      JackpotRewardRepository jackpotRewardRepository,
      JackpotRewardEntityToJackpotRewardResponseConverter toJackpotRewardResponseConverter,
      List<JackpotCalculatorService<?>> calculatorServices) {
    this.jackpotRepository = jackpotRepository;
    this.betRepository = betRepository;
    this.jackpotContributionRepository = jackpotContributionRepository;
    this.jackpotRewardRepository = jackpotRewardRepository;
    this.toJackpotRewardResponseConverter = toJackpotRewardResponseConverter;
    this.calculatorServices =
        calculatorServices.stream()
            .collect(
                Collectors.toUnmodifiableMap(JackpotCalculatorService::type, Function.identity()));
  }

  @Transactional
  public BetProcessingStats processBatch(List<BetEntity> betEntities) {
    log.info("Is about to processBatch of {} bets ", betEntities.size());

    var wonNum = 0;
    var lostNum = 0;
    for (final var betEntity : betEntities) {
      final var jackpotEntity = betEntity.getJackpot();
      final var contribution =
          getCalculator(jackpotEntity.type())
              .calculateContribution(jackpotEntity, betEntity.getStakeAmount());
      final var newPool =
          jackpotEntity.getCurrentPool().add(contribution).setScale(2, RoundingMode.HALF_UP);
      log.info(
          "Setting new current pool {}, current value {} for jackpotId {}",
          newPool,
          jackpotEntity.getCurrentPool(),
          jackpotEntity.getId());
      jackpotEntity.setCurrentPool(newPool);
      jackpotRepository.save(jackpotEntity);

      // ledger entry
      final var contributionEntity =
          JackpotContributionEntity.builder()
              .betId(betEntity.getId())
              .userId(betEntity.getUserId())
              .jackpotId(jackpotEntity.getId())
              .stakeAmount(betEntity.getStakeAmount())
              .contributionAmount(contribution)
              .currentJackpotAmount(newPool)
              .createdAt(Instant.now())
              .build();
      jackpotContributionRepository.save(contributionEntity);
      if (getCalculator(jackpotEntity.type()).evaluateWin(jackpotEntity)) {
        final var rewardAmount = jackpotEntity.getCurrentPool();
        final var reward =
            JackpotRewardEntity.builder()
                .betId(betEntity.getId())
                .userId(betEntity.getUserId())
                .jackpotId(jackpotEntity.getId())
                .jackpotRewardAmount(rewardAmount)
                .currentJackpotAmount(jackpotEntity.getCurrentPool())
                .createdAt(Instant.now())
                .build();
        jackpotRewardRepository.save(reward);

        jackpotEntity.reset();
        jackpotRepository.save(jackpotEntity);
        betRepository.save(betEntity.won());
        log.info(
            "Bet won: {}, jackpot pool version: {}, thread: {}",
            betEntity.getId(),
            jackpotEntity.getVersion(),
            Thread.currentThread().getName());
        wonNum++;
      } else {
        betRepository.save(betEntity.lost());
        log.info("Bet lost: {}", betEntity.getId());
        lostNum++;
      }
    }
    return new BetProcessingStats(wonNum, lostNum);
  }

  @Data
  @AllArgsConstructor
  public static class BetProcessingStats {
    private int wonNum;
    private int lostNum;
  }

  public JackpotRewardResponse getReward(UUID betExternalId) {
    final var betEntity =
        betRepository
            .findByExternalId(betExternalId)
            .orElseThrow(
                () -> new BetNotFoundException("Bet has not been found by id " + betExternalId));
    if (betEntity.isWon()) {
      return toJackpotRewardResponseConverter.convert(
          jackpotRewardRepository
              .findByBetId((betEntity.getId()))
              .orElseThrow(
                  () ->
                      new JackpotRewordNotFoundException(
                          "JackpotReward has not been found by betId " + betExternalId)),
          betExternalId);
    } else {
      throw new JackpotRewordNotFoundException(
          "JackpotReward has not been found by betId " + betExternalId);
    }
  }

  public JackpotBaseEntity getById(@NotNull Long jackpotId) {
    return jackpotRepository
        .findById(jackpotId)
        .orElseThrow(
            () ->
                new JackpotNotFoundException(
                    "Jackpot with id " + jackpotId + " has not been found"));
  }

  @SuppressWarnings("unchecked")
  private <T extends JackpotBaseEntity> JackpotCalculatorService<T> getCalculator(
      JackpotContributionType type) {
    return (JackpotCalculatorService<T>) calculatorServices.get(type);
  }
}
