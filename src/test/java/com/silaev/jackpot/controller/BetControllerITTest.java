package com.silaev.jackpot.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.silaev.jackpot.entity.BetStatus;
import com.silaev.jackpot.exception.BetAlreadyExistsException;
import com.silaev.jackpot.exception.JackpotNotFoundException;
import com.silaev.jackpot.request.BetRequest;
import com.silaev.jackpot.response.BetResponse;
import com.silaev.jackpot.service.BetRegistrationService;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(controllers = BetController.class)
@AutoConfigureMockMvc
class BetControllerITTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @MockitoBean private BetRegistrationService betRegistrationService;

  @Test
  void shouldRegisterBetSuccessfully() throws Exception {
    // GIVEN
    UUID betId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Long jackpotId = 1L;
    BigDecimal betAmount = new BigDecimal("50.50");

    var request = new BetRequest(betId, userId, jackpotId, betAmount);

    var response =
        BetResponse.builder()
            .betId(betId)
            .userId(userId)
            .jackpotId(jackpotId)
            .betAmount(betAmount)
            .status(BetStatus.SUBMITTED)
            .build();

    when(betRegistrationService.register(request)).thenReturn(response);

    // WHEN / THEN
    mockMvc
        .perform(
            post("/api/v1/bet")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isAccepted())
        .andExpect(jsonPath("$.betId").value(betId.toString()))
        .andExpect(jsonPath("$.userId").value(userId.toString()))
        .andExpect(jsonPath("$.jackpotId").value(jackpotId))
        .andExpect(jsonPath("$.betAmount").value(betAmount.doubleValue()))
        .andExpect(jsonPath("$.status").value(BetStatus.SUBMITTED.name()));
  }

  @Test
  void shouldFailWhenDuplicateBetId() throws Exception {
    // GIVEN
    var request = new BetRequest(UUID.randomUUID(), UUID.randomUUID(), 1L, new BigDecimal("50.50"));
    when(betRegistrationService.register(request))
        .thenThrow(new BetAlreadyExistsException("BetAlreadyExists"));

    // WHEN
    ResultActions resultActions =
        mockMvc.perform(
            post("/api/v1/bet")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

    // THEN
    resultActions.andExpect(status().isUnprocessableEntity());
  }

  @Test
  void shouldFailWhenJackpotIdNotFound() throws Exception {
    // GIVEN
    var request = new BetRequest(UUID.randomUUID(), UUID.randomUUID(), 1L, new BigDecimal("50.50"));
    when(betRegistrationService.register(request))
        .thenThrow(new JackpotNotFoundException("Jackpot not found"));

    // WHEN
    ResultActions resultActions =
        mockMvc.perform(
            post("/api/v1/bet")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

    // THEN
    resultActions.andExpect(status().isNotFound());
  }
}
