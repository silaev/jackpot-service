package com.silaev.jackpot.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Entity
@Table(
    name = "bet",
    indexes = {@Index(name = "idx_bet_external_id", columnList = "external_id", unique = true)})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@ToString
public class BetEntity extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "bet_seq")
  @SequenceGenerator(name = "bet_seq", sequenceName = "bet_sequence")
  private Long id;

  private UUID externalId;
  private UUID userId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "jackpot_id", nullable = false)
  private JackpotBaseEntity jackpot;

  private BigDecimal stakeAmount;

  @Enumerated(EnumType.STRING)
  private BetStatus status;

  public BetEntity lost() {
    this.status = BetStatus.LOST;
    return this;
  }

  public BetEntity won() {
    this.status = BetStatus.WON;
    return this;
  }

  public BetEntity submit() {
    this.status = BetStatus.SUBMITTED;
    return this;
  }

  public boolean isSubmitted() {
    return this.status == BetStatus.SUBMITTED;
  }

  public boolean isWon() {
    return this.status == BetStatus.WON;
  }
}
