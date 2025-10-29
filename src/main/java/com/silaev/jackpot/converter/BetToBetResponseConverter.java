package com.silaev.jackpot.converter;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.response.BetResponse;
import java.util.Objects;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class BetToBetResponseConverter implements Converter<BetEntity, BetResponse> {
  @Override
  public BetResponse convert(BetEntity source) {
    Objects.requireNonNull(source);
    return BetResponse.builder()
        .betId(source.getExternalId())
        .betAmount(source.getStakeAmount())
        .jackpotId(source.getJackpot().getId())
        .userId(source.getUserId())
        .status(source.getStatus())
        .build();
  }
}
