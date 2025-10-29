package com.silaev.jackpot.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.silaev.jackpot.JackpotServiceApplication;
import com.silaev.jackpot.config.TestKafkaConsumerConfig;
import com.silaev.jackpot.converter.BetEntityToBetMessageConverter;
import com.silaev.jackpot.converter.BetEntityToBetOutboxEntityConverter;
import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.BetStatus;
import com.silaev.jackpot.entity.FixedContributionJackpotEntity;
import com.silaev.jackpot.model.BetMessage;
import com.silaev.jackpot.repository.BetOutboxRepository;
import com.silaev.jackpot.repository.BetRepository;
import com.silaev.jackpot.repository.JackpotRepository;
import com.silaev.jackpot.service.BetService;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(classes = JackpotServiceApplication.class)
@EmbeddedKafka(
    partitions = 1,
    topics = {"${app.kafka.topic}"})
@Import(TestKafkaConsumerConfig.class)
@ActiveProfiles("test")
class BetOutboxJobITTest {
  @Autowired private BetRepository betRepository;
  @Autowired private BetEntityToBetMessageConverter betEntityToBetMessageConverter;
  @Autowired private JackpotRepository jackpotRepository;
  @Autowired private Consumer<Long, BetMessage> consumer;
  private BetOutboxJob betOutboxJob;
  @Autowired private BetOutboxRepository betOutboxRepository;
  @Autowired private BetEntityToBetOutboxEntityConverter betEntityToBetOutboxEntityConverter;
  @Autowired private KafkaTemplate<Long, BetMessage> kafkaTemplate;
  @Autowired private BetService betService;

  @Value("${app.kafka.topic}")
  private String topic;

  @BeforeEach
  void beforeEach() {
    betRepository.deleteAll();
    jackpotRepository.deleteAll();
    betOutboxJob =
        new BetOutboxJob(
            kafkaTemplate, betEntityToBetMessageConverter, betService, betOutboxRepository);

    // limitations of embeddedKafkaBroker to purge topic
    var records = consumer.poll(Duration.ofMillis(500));
    while (!records.isEmpty()) {
      records = consumer.poll(Duration.ofMillis(500));
    }
  }

  @AfterEach
  void afterEach() {
    consumer.close();
  }

  @Test
  void shouldPublishBet() {
    // GIVEN
    var jackpotEntity =
        jackpotRepository.save(
            FixedContributionJackpotEntity.builder()
                .name("fixed-jackpot-pool-01")
                .rewardChancePercent(BigDecimal.valueOf(0.5))
                .contributionPercent(BigDecimal.valueOf(2.0))
                .currentPool(BigDecimal.ZERO)
                .initialPool(BigDecimal.valueOf(1000))
                .build());
    var betEntity =
        betRepository.save(
            BetEntity.builder()
                .externalId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .jackpot(jackpotEntity)
                .stakeAmount(new BigDecimal("10.00"))
                .status(BetStatus.SUBMITTED)
                .build());
    betOutboxRepository.save(
        Objects.requireNonNull(betEntityToBetOutboxEntityConverter.convert(betEntity)));

    // WHEN
    betOutboxJob.publish();
    await()
        .atMost(Duration.ofSeconds(10))
        .untilAsserted(
            () -> {
              var outboxEntity = betOutboxRepository.findById(betEntity.getId()).orElseThrow();
              assertThat(outboxEntity.getPublished()).isTrue();
            });

    // THEN
    var betEntityUpdated = betRepository.findById(betEntity.getId()).orElseThrow();
    assertThat(betEntityUpdated.isSubmitted()).isTrue();
    var record = KafkaTestUtils.getSingleRecord(consumer, topic, Duration.ofSeconds(5));
    assertThat(record.value()).isEqualTo(betEntityToBetMessageConverter.convert(betEntity));
  }
}
