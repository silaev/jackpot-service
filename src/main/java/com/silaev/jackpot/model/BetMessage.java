package com.silaev.jackpot.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BetMessage {
  /**
   * For production-scale Kafka with multiple consumers use Avro or Protobuf and Schema Registry for
   * schema evolution.
   */
  @Builder.Default private int version = 1;

  private Long id;
  private UUID userId;
  private Long jackpotId;
  private BigDecimal stakeAmount;
  private Instant createdAt;
}
