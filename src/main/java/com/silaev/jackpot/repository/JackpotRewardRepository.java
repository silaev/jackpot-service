package com.silaev.jackpot.repository;

import com.silaev.jackpot.entity.JackpotRewardEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JackpotRewardRepository extends JpaRepository<JackpotRewardEntity, Long> {

  Optional<JackpotRewardEntity> findByBetId(Long id);
}
