package com.silaev.jackpot.repository;

import com.silaev.jackpot.entity.JackpotBaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JackpotRepository extends JpaRepository<JackpotBaseEntity, Long> {}
