package com.silaev.jackpot.repository;

import com.silaev.jackpot.entity.BetEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BetRepository extends JpaRepository<BetEntity, Long> {
  boolean existsByExternalId(UUID externalId);

  @Query("SELECT b FROM BetEntity b LEFT JOIN FETCH b.jackpot WHERE b.externalId = :externalId")
  Optional<BetEntity> findByExternalId(@Param("externalId") UUID externalId);

  @Query("SELECT b FROM BetEntity b LEFT JOIN FETCH b.jackpot WHERE b.id IN :ids")
  List<BetEntity> findAllByIdIn(@Param("ids") Collection<Long> ids);
}
