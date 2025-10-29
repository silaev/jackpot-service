package com.silaev.jackpot.consumer;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.exception.JackpotProcessingException;
import com.silaev.jackpot.exception.KafkaSendToDlqException;
import com.silaev.jackpot.model.BetMessage;
import com.silaev.jackpot.service.BetService;
import com.silaev.jackpot.service.JackpotService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    value = "spring.kafka.listener.auto-startup",
    havingValue = "true",
    matchIfMissing = true)
@Slf4j
public class BetConsumer {

  private final JackpotService jackpotService;
  private final BetService betService;
  private final KafkaTemplate<Long, BetMessage> kafkaTemplate;
  private final String dlqTopic;

  public BetConsumer(
      JackpotService jackpotService,
      BetService betService,
      KafkaTemplate<Long, BetMessage> kafkaTemplate,
      @Value("${app.kafka.dlq-topic}") String dlqTopic) {
    this.jackpotService = jackpotService;
    this.betService = betService;
    this.kafkaTemplate = kafkaTemplate;
    this.dlqTopic = dlqTopic;
  }

  /**
   * Fetches max.poll.records which is currently 10. If more than 50 then consider transaction flush
   * in each 50
   *
   * @param records
   * @param ack
   * @return
   */
  @KafkaListener(
      topics = "${app.kafka.topic}",
      groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "kafkaListenerContainerFactory")
  public ConsumerStats listen(List<ConsumerRecord<Long, BetMessage>> records, Acknowledgment ack) {
    if (records == null || records.isEmpty()) {
      ack.acknowledge();
      return ConsumerStats.builder()
          .validBetsProcessed(0)
          .invalidBetsProcessed(0)
          .isAcknowledged(true)
          .build();
    }
    log.info("Received {} records from Kafka", records.size());
    var invalidBetsProcessed = 0;
    final int validBetsProcessed;

    final Map<Long, ConsumerRecord<Long, BetMessage>> recordsIdx =
        records.stream().collect(Collectors.toMap(r -> r.value().getId(), Function.identity()));

    final var betEntitiesIdx =
        betService.findAll(recordsIdx.keySet()).stream()
            .collect(Collectors.toMap(BetEntity::getId, Function.identity()));

    final var invalidBets = betEntitiesIdx.values().stream().filter(b -> !b.isSubmitted()).toList();

    for (final var bet : invalidBets) {
      if (log.isWarnEnabled()) {
        log.warn(
            "Found invalidBets: {}",
            invalidBets.stream()
                .map(it -> String.valueOf(it.getId()) + ":" + it.getStatus())
                .collect(Collectors.joining(", ")));
      }
      final var record = recordsIdx.get(bet.getId());
      try {
        kafkaTemplate
            .send(dlqTopic, bet.getJackpot().getId(), record.value())
            .whenComplete(
                (result, ex) -> {
                  if (ex != null) {
                    log.error(
                        "Kafka send to DLQ failed for betEntity {}: {}",
                        bet.getId(),
                        ex.getMessage());
                  } else {
                    log.warn("Bet {} sent successfully to Kafka", bet.getId());
                  }
                });
        invalidBetsProcessed++;
      } catch (Exception e) {
        log.error("Failed to send bet with id {} to DLQ", bet.getId(), e);
        throw new KafkaSendToDlqException(
            "Failed to send bet with id " + bet.getId() + " to DLQ", e);
      }
    }

    final var validBetsOrdered =
        records.stream()
            .map(r -> betEntitiesIdx.get(r.value().getId()))
            .filter(BetEntity::isSubmitted)
            .toList();
    validBetsProcessed = validBetsOrdered.size();

    try {
      jackpotService.processBatch(validBetsOrdered);
      ack.acknowledge();
    } catch (Exception ex) {
      throw new JackpotProcessingException("Failed to process batch", ex);
    }
    return ConsumerStats.builder()
        .invalidBetsProcessed(invalidBetsProcessed)
        .validBetsProcessed(validBetsProcessed)
        .isAcknowledged(true)
        .build();
  }

  @Builder
  public record ConsumerStats(
      int invalidBetsProcessed, int validBetsProcessed, boolean isAcknowledged) {}
}
