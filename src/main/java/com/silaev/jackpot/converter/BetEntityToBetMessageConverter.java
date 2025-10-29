package com.silaev.jackpot.converter;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.model.BetMessage;
import java.util.Objects;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class BetEntityToBetMessageConverter implements Converter<BetEntity, BetMessage> {
  @Override
  public BetMessage convert(BetEntity source) {
    Objects.requireNonNull(source);
    return BetMessage.builder()
        .id(source.getId())
        .stakeAmount(source.getStakeAmount())
        .jackpotId(source.getJackpot().getId())
        .userId(source.getUserId())
        .createdAt(source.getCreatedAt())
        .build();
  }
}
