package com.silaev.jackpot.service;

import com.silaev.jackpot.converter.BetEntityToBetOutboxEntityConverter;
import com.silaev.jackpot.converter.BetRequestToBetEntityConverter;
import com.silaev.jackpot.converter.BetToBetResponseConverter;
import com.silaev.jackpot.repository.BetOutboxRepository;
import com.silaev.jackpot.request.BetRequest;
import com.silaev.jackpot.response.BetResponse;
import jakarta.transaction.Transactional;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
@Slf4j
public class BetRegistrationService {
  private final BetService betService;
  private final JackpotService jackpotService;
  private final BetToBetResponseConverter betToBetResponseConverter;
  private final BetRequestToBetEntityConverter betRequestToBetEntityConverter;
  private final BetOutboxRepository betOutboxRepository;
  private final BetEntityToBetOutboxEntityConverter betEntityToBetOutboxEntityConverter;

  @Transactional
  public BetResponse register(BetRequest betRequest) {
    final var betExternalId = betRequest.getBetId();
    betService.checkIfExistsByExternalId(betExternalId);
    final var jackpotEntity = jackpotService.getById(betRequest.getJackpotId());
    // we assume here that userId was already validated as a part of security flow
    final var betEntity =
        betService.save(betRequestToBetEntityConverter.convert(betRequest, jackpotEntity).submit());
    betOutboxRepository.save(
        Objects.requireNonNull(betEntityToBetOutboxEntityConverter.convert(betEntity)));
    return betToBetResponseConverter.convert(betEntity);
  }
}
