package com.silaev.jackpot.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BetRequest {
  /** Should be globally unique UUID */
  @NotNull private UUID betId;

  /** Should be part of JWT. We keep it here for the sake of simplicity */
  @NotNull private UUID userId;

  @NotNull private Long jackpotId;

  @NotNull
  @Min(value = 1)
  private BigDecimal betAmount;
}
