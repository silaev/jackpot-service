package com.silaev.jackpot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("FIXED")
@Table(name = "fixed_jackpot")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@ToString(callSuper = true)
public final class FixedContributionJackpotEntity extends JackpotBaseEntity {

  @Column(nullable = false)
  private BigDecimal contributionPercent; // e.g. 2.0 = 2%

  @Column(nullable = false)
  private BigDecimal rewardChancePercent; // e.g. 0.5 = 0.5%

  @Override
  public JackpotContributionType type() {
    return JackpotContributionType.FIXED;
  }
}
