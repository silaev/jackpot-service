package com.silaev.jackpot.job;

import com.silaev.jackpot.converter.BetEntityToBetMessageConverter;
import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.BetOutboxEntity;
import com.silaev.jackpot.exception.FailedToPublishBet;
import com.silaev.jackpot.model.BetMessage;
import com.silaev.jackpot.repository.BetOutboxRepository;
import com.silaev.jackpot.service.BetService;
import jakarta.transaction.Transactional;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
    name = {"app.job.bet-outbox-reader.enabled"},
    havingValue = "true")
public class BetOutboxJob {
  public static final int MAX_RECORDS = 50;
  private final KafkaTemplate<Long, BetMessage> kafkaTemplate;
  private final BetEntityToBetMessageConverter betEntityToBetMessageConverter;
  private final BetService betService;
  private final BetOutboxRepository betOutboxRepository;

  @Scheduled(fixedDelayString = "${app.job.bet-outbox-reader.fixed-delay}")
  @Transactional
  public void publish() {
    log.info("Publishing bet outbox");
    final var betOutboxEntities = betOutboxRepository.findAllToPublish(MAX_RECORDS);
    final var betEntitiesIdx =
        betService.findAll(betOutboxEntities.stream().map(BetOutboxEntity::getId).toList()).stream()
            .collect(Collectors.toUnmodifiableMap(BetEntity::getId, Function.identity()));
    for (final var betOutboxEntity : betOutboxEntities) {
      final var betEntity = betEntitiesIdx.get(betOutboxEntity.getId());
      final var betMessage = betEntityToBetMessageConverter.convert(betEntity);
      final var message =
          MessageBuilder.withPayload(betMessage)
              .setHeader(KafkaHeaders.KEY, betEntity.getJackpot().getId())
              .build();
      try {
        // TODO: put timeout in config
        kafkaTemplate.send(message).get(2, TimeUnit.SECONDS);
        betOutboxRepository.save(betOutboxEntity.publish());
      } catch (Exception e) {
        betService.save(betEntity.submit());
        throw new FailedToPublishBet("Failed to publish bet with id " + betEntity.getId(), e);
      }
    }
  }
}
