package com.silaev.jackpot.consumer;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.BetStatus;
import com.silaev.jackpot.entity.FixedContributionJackpotEntity;
import com.silaev.jackpot.exception.JackpotProcessingException;
import com.silaev.jackpot.exception.KafkaSendToDlqException;
import com.silaev.jackpot.model.BetMessage;
import com.silaev.jackpot.service.BetService;
import com.silaev.jackpot.service.JackpotService;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.SendResult;

class BetConsumerTest {

  private final BetService betService = mock(BetService.class);
  private final JackpotService jackpotService = mock(JackpotService.class);
  private final KafkaTemplate<Long, BetMessage> kafkaTemplate = mock(KafkaTemplate.class);
  private final Acknowledgment ack = mock(Acknowledgment.class);
  private final String dlqTopic = "jackpot-bets.DLT";
  private final BetConsumer listener =
      new BetConsumer(jackpotService, betService, kafkaTemplate, dlqTopic);

  private ConsumerRecord<Long, BetMessage> validRecord;
  private ConsumerRecord<Long, BetMessage> invalidRecord;
  private BetEntity validBet;
  private BetEntity invalidBet;
  private FixedContributionJackpotEntity jackpot;

  @BeforeEach
  void setUp() {
    validRecord =
        new ConsumerRecord<>(
            "jackpot-bets",
            0,
            0L,
            1L,
            BetMessage.builder()
                .id(1L)
                .userId(UUID.randomUUID())
                .jackpotId(1L)
                .stakeAmount(BigDecimal.TEN)
                .build());
    invalidRecord =
        new ConsumerRecord<>(
            "jackpot-bets",
            0,
            1L,
            1L,
            BetMessage.builder()
                .id(2L)
                .userId(UUID.randomUUID())
                .jackpotId(1L)
                .stakeAmount(BigDecimal.TEN)
                .build());
    jackpot =
        FixedContributionJackpotEntity.builder()
            .id(1L)
            .name("fixed-pool")
            .currentPool(BigDecimal.valueOf(1000))
            .initialPool(BigDecimal.valueOf(100))
            .contributionPercent(BigDecimal.valueOf(5.0))
            .rewardChancePercent(BigDecimal.valueOf(10.0))
            .build();

    validBet = BetEntity.builder().id(1L).status(BetStatus.SUBMITTED).jackpot(jackpot).build();
    invalidBet = BetEntity.builder().id(2L).status(BetStatus.WON).jackpot(jackpot).build();
  }

  @Test
  @DisplayName("Should send invalid bets to DLQ, process valid bets, and acknowledge")
  void shouldProcessBetsCorrectly() throws Exception {
    // GIVEN
    var records = List.of(validRecord, invalidRecord);
    when(betService.findAll(anyCollection())).thenReturn(List.of(validBet, invalidBet));
    when(kafkaTemplate.send(anyString(), anyLong(), any(BetMessage.class)))
        .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

    // WHEN
    var consumerStats = listener.listen(records, ack);

    // THEN
    assertThat(consumerStats.invalidBetsProcessed()).isEqualTo(1);
    assertThat(consumerStats.validBetsProcessed()).isEqualTo(1);
    assertThat(consumerStats.isAcknowledged()).isTrue();
  }

  @Test
  @DisplayName("Should acknowledge immediately if records are empty")
  void shouldAcknowledgeEmptyRecords() {
    assertThat(listener.listen(Collections.emptyList(), ack))
        .isEqualTo(
            BetConsumer.ConsumerStats.builder()
                .validBetsProcessed(0)
                .invalidBetsProcessed(0)
                .isAcknowledged(true)
                .build());
  }

  @Test
  @DisplayName("Should propagate exception if sending to DLQ fails")
  void shouldFailOnDlqSendError() {
    // GIVEN
    var records = List.of(invalidRecord);
    when(betService.findAll(anyCollection())).thenReturn(List.of(invalidBet));
    when(kafkaTemplate.send(anyString(), anyLong(), any(BetMessage.class)))
        .thenThrow(new RuntimeException("DLQ failure"));

    // WHEN
    ThrowingCallable throwingCallable = () -> listener.listen(records, ack);

    // THEN
    assertThatThrownBy(throwingCallable).isInstanceOf(KafkaSendToDlqException.class);
  }

  @Test
  @DisplayName("Should propagate exception if batch processing fails")
  void shouldFailOnBatchProcessingError() throws Exception {
    // GIVEN
    List<ConsumerRecord<Long, BetMessage>> records = List.of(validRecord);
    when(betService.findAll(anyCollection())).thenReturn(List.of(validBet));
    doThrow(new RuntimeException("DB failure")).when(jackpotService).processBatch(anyList());

    // WHEN
    ThrowingCallable throwingCallable = () -> listener.listen(records, ack);

    // THEN
    assertThatThrownBy(throwingCallable)
        .isInstanceOf(JackpotProcessingException.class)
        .hasMessageContaining("Failed to process batch");
  }

  @Test
  @DisplayName("Should preserve order of valid bets")
  void shouldPreserveOrderOfValidBets() {
    // GIVEN
    ConsumerRecord<Long, BetMessage> r1 =
        new ConsumerRecord<>(
            "t",
            0,
            0L,
            1L,
            BetMessage.builder()
                .id(1L)
                .userId(UUID.randomUUID())
                .jackpotId(1L)
                .stakeAmount(BigDecimal.ONE)
                .build());
    ConsumerRecord<Long, BetMessage> r2 =
        new ConsumerRecord<>(
            "t",
            0,
            1L,
            1L,
            BetMessage.builder()
                .id(2L)
                .userId(UUID.randomUUID())
                .jackpotId(1L)
                .stakeAmount(BigDecimal.ONE)
                .build());
    ConsumerRecord<Long, BetMessage> r3 =
        new ConsumerRecord<>(
            "t",
            0,
            2L,
            1L,
            BetMessage.builder()
                .id(3L)
                .userId(UUID.randomUUID())
                .jackpotId(1L)
                .stakeAmount(BigDecimal.ONE)
                .build());

    BetEntity b1 = BetEntity.builder().id(1L).status(BetStatus.SUBMITTED).jackpot(jackpot).build();
    BetEntity b2 = BetEntity.builder().id(2L).status(BetStatus.SUBMITTED).jackpot(jackpot).build();
    BetEntity b3 = BetEntity.builder().id(3L).status(BetStatus.SUBMITTED).jackpot(jackpot).build();

    List<ConsumerRecord<Long, BetMessage>> records = List.of(r1, r2, r3);
    when(betService.findAll(anyCollection())).thenReturn(List.of(b3, b1, b2));

    // WHEN
    listener.listen(records, ack);

    // THEN
    ArgumentCaptor<List<BetEntity>> captor = ArgumentCaptor.forClass(List.class);
    verify(jackpotService).processBatch(captor.capture());

    assertThat(captor.getValue()).containsExactly(b1, b2, b3);
  }
}
