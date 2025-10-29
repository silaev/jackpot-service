package com.silaev.jackpot.response;

import com.silaev.jackpot.entity.BetStatus;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BetResponse {
  private UUID betId;

  /** Should be part of JWT. We keep it here for the sake of simplicity */
  private UUID userId;

  private Long jackpotId;
  private BigDecimal betAmount;
  private BetStatus status;
}
