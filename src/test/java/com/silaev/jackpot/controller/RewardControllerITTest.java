package com.silaev.jackpot.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.silaev.jackpot.response.JackpotRewardResponse;
import com.silaev.jackpot.service.JackpotService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(controllers = RewardController.class)
@AutoConfigureMockMvc
class RewardControllerITTest {
  @Autowired private MockMvc mockMvc;
  @MockitoBean private JackpotService jackpotService;

  @Test
  void shouldGetJackpotReword() throws Exception {
    // GIVEN
    UUID betExternalId = UUID.randomUUID();
    JackpotRewardResponse rewardResponse =
        JackpotRewardResponse.builder()
            .betId(betExternalId)
            .jackpotId(1L)
            .jackpotRewardAmount(BigDecimal.TEN)
            .currentJackpotAmount(BigDecimal.valueOf(11))
            .createdAt(Instant.now())
            .build();

    when(jackpotService.getReward(betExternalId)).thenReturn(rewardResponse);

    // WHEN
    ResultActions resultActions =
        mockMvc.perform(
            get("/api/v1/reward/bet/{betId}", betExternalId.toString())
                .contentType(MediaType.APPLICATION_JSON));

    // THEN
    resultActions
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.betId").value(betExternalId.toString()))
        .andExpect(jsonPath("$.jackpotId").value(rewardResponse.getJackpotId()))
        .andExpect(jsonPath("$.jackpotRewardAmount").value(rewardResponse.getJackpotRewardAmount()))
        .andExpect(
            jsonPath("$.currentJackpotAmount").value(rewardResponse.getCurrentJackpotAmount()));
  }
}
