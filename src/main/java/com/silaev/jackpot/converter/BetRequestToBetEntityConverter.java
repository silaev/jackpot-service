package com.silaev.jackpot.converter;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.JackpotBaseEntity;
import com.silaev.jackpot.request.BetRequest;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class BetRequestToBetEntityConverter {
  public BetEntity convert(BetRequest betRequest, JackpotBaseEntity jackpotEntity) {
    Objects.requireNonNull(betRequest);
    Objects.requireNonNull(jackpotEntity);
    return BetEntity.builder()
        .externalId(betRequest.getBetId())
        .stakeAmount(betRequest.getBetAmount())
        .jackpot(jackpotEntity)
        .userId(betRequest.getUserId())
        .build();
  }
}
