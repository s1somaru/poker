package oit.is.team5.pokergame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.service.GameService;

@WebMvcTest(BetController.class)
@AutoConfigureMockMvc(addFilters = false)
class BetControllerTest {

  @Autowired
  MockMvc mockMvc;

  @MockitoBean
  GameService gameService;

  // Issue #15 AC1
  @Test
  void 自分のターンならベット選択肢が表示される() throws Exception {
    when(gameService.isStarted()).thenReturn(true);
    when(gameService.getRoundState()).thenReturn(new RoundState(1, "akari"));

    mockMvc.perform(get("/bet").sessionAttr("username", "akari"))
        .andExpect(status().isOk())
        .andExpect(view().name("bet"))
        .andExpect(content().string(containsString("コール")))
        .andExpect(content().string(containsString("レイズ")))
        .andExpect(content().string(containsString("フォールド")))
        .andExpect(content().string(containsString("ベット額")));
  }

  // Issue #15 AC2
  @Test
  void 入力内容を確認すると選択とベット額がフォームに保持される() throws Exception {
    when(gameService.isStarted()).thenReturn(true);
    when(gameService.getRoundState()).thenReturn(new RoundState(1, "akari"));

    mockMvc.perform(post("/bet/confirm")
        .sessionAttr("username", "akari")
        .param("action", "RAISE")
        .param("betAmount", "100"))
        .andExpect(status().isOk())
        .andExpect(view().name("bet"))
        .andExpect(content().string(containsString("name=\"action\" value=\"RAISE\" checked")))
        .andExpect(content().string(containsString("name=\"betAmount\"")))
        .andExpect(content().string(containsString("value=\"100\"")))
        .andExpect(content().string(containsString("確認内容")))
        .andExpect(content().string(containsString("レイズ")));
  }
}
