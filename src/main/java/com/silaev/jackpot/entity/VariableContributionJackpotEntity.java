package com.silaev.jackpot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("VARIABLE")
@Table(name = "variable_jackpot")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
public class VariableContributionJackpotEntity extends JackpotBaseEntity {

  @Column(nullable = false)
  private BigDecimal baseContributionPercent; // 5.0 => 5%

  @Column(nullable = false)
  private BigDecimal decayFactor; // e.g. 0.5

  @Column(nullable = false)
  private BigDecimal baseRewardChancePercent; // e.g. 0.25

  @Column(nullable = false)
  private BigDecimal maxRewardChancePercent; // e.g. 100.0

  @Column(nullable = false)
  private BigDecimal maxPool;

  @Override
  public JackpotContributionType type() {
    return JackpotContributionType.VARIABLE;
  }
}
