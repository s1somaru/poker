package oit.is.team5.pokergame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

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

  // Issue #17 で使う、対戦開始済みの状態と参加者ごとの額を設定する。
  private void givenBets(String currentPlayer, int a, int b, int c, int d) {
    when(gameService.isStarted()).thenReturn(true);
    when(gameService.getRoundState()).thenReturn(new RoundState(1, currentPlayer));
    when(gameService.getPlayers()).thenReturn(List.of("a", "b", "c", "d"));
    int[] amounts = {a, b, c, d};
    String[] names = {"a", "b", "c", "d"};
    int highest = 0;
    int total = 0;
    for (int i = 0; i < names.length; i++) {
      when(gameService.getStageBetAmount(names[i])).thenReturn(amounts[i]);
      when(gameService.getTotalBetAmount(names[i])).thenReturn(amounts[i]);
      highest = Math.max(highest, amounts[i]);
      total += amounts[i];
    }
    when(gameService.getHighestStageBet()).thenReturn(highest);
    when(gameService.getStageBetTotal()).thenReturn(total);
  }

  // Issue #17 AC1
  @Test
  void 参加者ごとに今の段階と対戦全体で出した額が表示される() throws Exception {
    givenBets("c", 50, 50, 0, 0);

    mockMvc.perform(get("/bet").sessionAttr("username", "a"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("<tr><td>a</td><td>50</td><td>50</td></tr>")))
        .andExpect(content().string(containsString("<tr><td>b</td><td>50</td><td>50</td></tr>")))
        .andExpect(content().string(containsString("<tr><td>c</td><td>0</td><td>0</td></tr>")))
        .andExpect(content().string(containsString("<tr><td>d</td><td>0</td><td>0</td></tr>")));
  }

  // Issue #17 AC2
  @Test
  void そろえる額と今の段階のベット合計が表示される() throws Exception {
    givenBets("c", 50, 80, 0, 0);

    mockMvc.perform(get("/bet").sessionAttr("username", "a"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("そろえる額：80")))
        .andExpect(content().string(containsString("今の段階のベット合計：130")));
  }

  // Issue #17 AC3
  @Test
  void 自分のターンでなくてもベットの状況が表示される() throws Exception {
    givenBets("c", 50, 80, 0, 0);

    mockMvc.perform(get("/bet").sessionAttr("username", "d"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("あなたのターンではありません")))
        .andExpect(content().string(containsString("<tr><td>b</td><td>80</td><td>80</td></tr>")))
        .andExpect(content().string(containsString("そろえる額：80")))
        .andExpect(content().string(containsString("今の段階のベット合計：130")));
  }

  // Issue #17 AC4
  @Test
  void まだ誰もベットしていなければすべて0で表示される() throws Exception {
    givenBets("a", 0, 0, 0, 0);

    mockMvc.perform(get("/bet").sessionAttr("username", "a"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("<tr><td>a</td><td>0</td><td>0</td></tr>")))
        .andExpect(content().string(containsString("<tr><td>d</td><td>0</td><td>0</td></tr>")))
        .andExpect(content().string(containsString("そろえる額：0")))
        .andExpect(content().string(containsString("今の段階のベット合計：0")));
  }
}
