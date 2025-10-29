package com.silaev.jackpot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

@Entity
@Table(name = "jackpot")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "jackpot_type")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Slf4j
public abstract class JackpotBaseEntity extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private BigDecimal initialPool;

  @Column(nullable = false)
  private BigDecimal currentPool;

  @Column(nullable = false, updatable = false)
  public void reset() {
    log.info(
        "Resetting JackpotBaseEntity {}, ver {}, currentPool: {}, initialPool: {}",
        name,
        getVersion(),
        currentPool,
        initialPool);
    this.currentPool = this.initialPool;
  }

  public abstract JackpotContributionType type();
}
