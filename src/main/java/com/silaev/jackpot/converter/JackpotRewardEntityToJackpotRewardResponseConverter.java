package com.silaev.jackpot.converter;

import com.silaev.jackpot.entity.JackpotRewardEntity;
import com.silaev.jackpot.response.JackpotRewardResponse;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JackpotRewardEntityToJackpotRewardResponseConverter {
  public JackpotRewardResponse convert(JackpotRewardEntity source, UUID betExternalId) {
    return JackpotRewardResponse.builder()
        .betId(betExternalId)
        .jackpotId(source.getJackpotId())
        .jackpotRewardAmount(source.getJackpotRewardAmount())
        .currentJackpotAmount(source.getCurrentJackpotAmount())
        .createdAt(source.getCreatedAt())
        .userId(source.getUserId())
        .build();
  }
}
