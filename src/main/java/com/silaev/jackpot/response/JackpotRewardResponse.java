package com.silaev.jackpot.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class JackpotRewardResponse {

  private UUID betId;

  private UUID userId;

  private Long jackpotId;

  private BigDecimal jackpotRewardAmount;

  private BigDecimal currentJackpotAmount;

  private Instant createdAt;
}
