package com.silaev.jackpot.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "bet_outbox")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@ToString
public class BetOutboxEntity extends BaseEntity {
  @Id private Long id;

  private UUID externalId;
  private UUID userId;

  private Long jackpotId;

  private BigDecimal stakeAmount;
  @Builder.Default private Boolean published = false;

  public BetOutboxEntity publish() {
    this.published = true;
    return this;
  }
}
