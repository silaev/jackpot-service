package com.silaev.jackpot.controller;

import com.silaev.jackpot.request.BetRequest;
import com.silaev.jackpot.response.BetResponse;
import com.silaev.jackpot.service.BetRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BetController {
  private final BetRegistrationService betRegistrationService;

  @PostMapping("/bet")
  public ResponseEntity<BetResponse> register(@Valid @RequestBody BetRequest betRequest) {
    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(betRegistrationService.register(betRequest));
  }
}
