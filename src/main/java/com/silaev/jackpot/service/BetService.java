package com.silaev.jackpot.service;

import com.silaev.jackpot.entity.BetEntity;
import com.silaev.jackpot.exception.BetAlreadyExistsException;
import com.silaev.jackpot.repository.BetRepository;
import jakarta.transaction.Transactional;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class BetService {
  public static final int MAX_RECORDS = 50;
  private final BetRepository betRepository;

  public void checkIfExistsByExternalId(UUID betId) {
    if (betRepository.existsByExternalId(betId)) {
      throw new BetAlreadyExistsException("Bet with id " + betId + " already exists");
    }
  }

  @Transactional
  public BetEntity save(BetEntity betEntity) {
    return betRepository.save(betEntity);
  }

  public List<BetEntity> findAll(Collection<Long> externalIds) {
    if (externalIds.size() > MAX_RECORDS) {
      throw new IllegalArgumentException("External Ids size greater than " + MAX_RECORDS);
    }
    return betRepository.findAllByIdIn(externalIds);
  }

  public List<BetEntity> saveAll(List<BetEntity> bets) {
    return betRepository.saveAll(bets);
  }
}
