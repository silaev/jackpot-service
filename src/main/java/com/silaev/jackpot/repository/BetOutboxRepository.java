package com.silaev.jackpot.repository;

import com.silaev.jackpot.entity.BetOutboxEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BetOutboxRepository extends JpaRepository<BetOutboxEntity, Long> {
  @Query(
      value =
          "SELECT * FROM bet_outbox "
              + "WHERE published = false "
              + "ORDER BY created_at "
              + "LIMIT :maxRecords FOR UPDATE SKIP LOCKED",
      nativeQuery = true)
  List<BetOutboxEntity> findAllToPublish(@Param("maxRecords") int maxRecords);
}
