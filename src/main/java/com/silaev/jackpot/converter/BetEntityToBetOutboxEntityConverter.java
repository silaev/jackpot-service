package com.silaev.jackpot.converter;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.entity.BetOutboxEntity;
import java.util.Objects;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class BetEntityToBetOutboxEntityConverter implements Converter<BetEntity, BetOutboxEntity> {
  @Override
  public BetOutboxEntity convert(BetEntity source) {
    Objects.requireNonNull(source);
    return BetOutboxEntity.builder()
        .id(source.getId())
        .externalId(source.getExternalId())
        .stakeAmount(source.getStakeAmount())
        .jackpotId(source.getJackpot().getId())
        .userId(source.getUserId())
        .createdAt(source.getCreatedAt())
        .build();
  }
}
