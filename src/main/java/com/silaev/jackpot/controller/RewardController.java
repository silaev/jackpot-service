package com.silaev.jackpot.controller;

import com.silaev.jackpot.response.JackpotRewardResponse;
import com.silaev.jackpot.service.JackpotService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RewardController {
  private final JackpotService jackpotService;

  @GetMapping("/reward/bet/{id}")
  public JackpotRewardResponse getReward(@PathVariable("id") UUID id) {
    return jackpotService.getReward(id);
  }
}
