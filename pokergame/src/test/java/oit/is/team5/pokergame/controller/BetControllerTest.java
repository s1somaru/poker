package oit.is.team5.pokergame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import oit.is.team5.pokergame.model.BetResult;
import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.service.GameService;

// 対戦画面からベット画面へのリンク（#42 AC1）も確かめるため、GameControllerも読み込む。
@WebMvcTest({BetController.class, GameController.class})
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

  /** 本物の GameService で対戦を始める。残高とターンが実際に変わることを確かめるテストで使う。 */
  private GameService startedService() {
    GameService service = new GameService();
    assertTrue(service.start(List.of("a", "b", "c", "d")));
    return service;
  }

  /** 本物の GameService を使う BetController だけを動かす。画面の文は確かめられない。 */
  private MockMvc mockMvcWith(GameService service) {
    return MockMvcBuilders.standaloneSetup(new BetController(service)).build();
  }

  /** ベットを拒否する GameService の偽物を設定する。 */
  private void givenRejected(String player, String action, int raiseAmount, String reason) {
    when(gameService.takeAction(player, action, raiseAmount))
        .thenReturn(new BetResult(player, action, 0, 0, 0, 1000, false, reason));
  }

  // Issue #42 AC1
  @Test
  void 対戦画面のベットするリンクからベット画面を開ける() throws Exception {
    givenBets("a", 0, 0, 0, 0);

    mockMvc.perform(get("/game").sessionAttr("username", "a"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("<a href=\"/bet\">ベットする</a>")));
    mockMvc.perform(get("/bet").sessionAttr("username", "a"))
        .andExpect(status().isOk())
        .andExpect(view().name("bet"));
  }

  // Issue #42 AC2
  @Test
  void コールに必要な額が表示される() throws Exception {
    givenBets("b", 50, 0, 0, 0);
    mockMvc.perform(get("/bet").sessionAttr("username", "b"))
        .andExpect(content().string(containsString("コールに必要な額：50")))
        .andExpect(content().string(not(containsString("チェックできます"))));

    // すでに30を出していれば、差の20だけでよい。
    givenBets("b", 50, 30, 0, 0);
    mockMvc.perform(get("/bet").sessionAttr("username", "b"))
        .andExpect(content().string(containsString("コールに必要な額：20")));
  }

  // Issue #42 AC2
  @Test
  void 最高額にそろっていればチェックできると表示される() throws Exception {
    givenBets("b", 50, 50, 0, 0);

    mockMvc.perform(get("/bet").sessionAttr("username", "b"))
        .andExpect(content().string(containsString("チェックできます")))
        .andExpect(content().string(not(containsString("コールに必要な額"))));
  }

  // Issue #42 AC3
  @Test
  void コールすると必要な額が減り次の参加者のターンになる() throws Exception {
    GameService service = startedService();
    assertTrue(service.takeAction("a", "RAISE", 50).accepted());

    // レイズ以外では、上乗せ額が送られてこなくてもよい。
    mockMvcWith(service).perform(post("/bet/place").sessionAttr("username", "b")
        .param("action", "CALL"))
        .andExpect(redirectedUrl("/game"));

    assertEquals(950, service.getChipBalance("b"));
    assertEquals("c", service.getRoundState().currentPlayer());
  }

  // Issue #42 AC4
  @Test
  void レイズすると上乗せ額が減る() throws Exception {
    GameService service = startedService();

    mockMvcWith(service).perform(post("/bet/place").sessionAttr("username", "a")
        .param("action", "RAISE").param("betAmount", "100"))
        .andExpect(redirectedUrl("/game"));

    assertEquals(900, service.getChipBalance("a"));
    assertEquals("b", service.getRoundState().currentPlayer());
  }

  // Issue #42 AC5
  @Test
  void フォールドすると残高は変わらず次の参加者のターンになる() throws Exception {
    GameService service = startedService();

    mockMvcWith(service).perform(post("/bet/place").sessionAttr("username", "a")
        .param("action", "FOLD"))
        .andExpect(redirectedUrl("/game"));

    assertEquals(1000, service.getChipBalance("a"));
    assertEquals("b", service.getRoundState().currentPlayer());
    assertEquals(List.of("a"), service.getFoldedPlayers());
  }

  // Issue #42 AC6
  @Test
  void 残高が足りなければ実行されず残高もターンも変わらない() throws Exception {
    GameService service = startedService();
    assertTrue(service.takeAction("a", "RAISE", 50).accepted());

    // 951は「そろえる50＋951」で残高を超える。最後の2つは、intに入らない大きさ。
    for (String amount : List.of("951", "1001", "2147483647", "99999999999")) {
      mockMvcWith(service).perform(post("/bet/place").sessionAttr("username", "b")
          .param("action", "RAISE").param("betAmount", amount))
          .andExpect(view().name("bet"))
          .andExpect(model().attribute("errorMessage", "チップが足りません。フォールドしてください"));
    }

    assertEquals(1000, service.getChipBalance("b"));
    assertEquals("b", service.getRoundState().currentPlayer());
  }

  // Issue #42 AC6
  @Test
  void コールの残高が足りなければメッセージが表示される() throws Exception {
    givenBets("a", 0, 50, 0, 0);
    givenRejected("a", "CALL", 0, "残高が不足しています");

    mockMvc.perform(post("/bet/place").sessionAttr("username", "a").param("action", "CALL"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("チップが足りません。フォールドしてください")));
  }

  // Issue #42 AC7
  @Test
  void 行動中ではない参加者のベットは実行されない() throws Exception {
    GameService service = startedService();
    mockMvcWith(service).perform(post("/bet/place").sessionAttr("username", "b")
        .param("action", "RAISE").param("betAmount", "100"))
        .andExpect(view().name("bet"));
    assertEquals(1000, service.getChipBalance("b"));
    assertEquals("a", service.getRoundState().currentPlayer());

    givenBets("a", 0, 0, 0, 0);
    when(gameService.getChipBalance("b")).thenReturn(1000);
    givenRejected("b", "RAISE", 100, "あなたのターンではありません");
    mockMvc.perform(post("/bet/place").sessionAttr("username", "b")
        .param("action", "RAISE").param("betAmount", "100"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("あなたのターンではありません")));
  }

  // Issue #42：参加者以外を GameService に渡すと例外になるため、その前に止める。
  @Test
  void 参加者以外とログインしていない人のベットは実行されない() throws Exception {
    givenBets("a", 0, 0, 0, 0);

    mockMvc.perform(post("/bet/place").sessionAttr("username", "x").param("action", "CALL"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("あなたのターンではありません")));
    mockMvc.perform(post("/bet/place").param("action", "CALL"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("あなたのターンではありません")));

    verify(gameService, never()).takeAction(any(), any(), anyInt());
  }

  @Test
  void レイズの上乗せ額が正しくなければ理由が表示され入力が残る() throws Exception {
    givenBets("a", 0, 0, 0, 0);
    when(gameService.getChipBalance("a")).thenReturn(1000);
    for (String amount : List.of("", "abc", "10.5")) {
      mockMvc.perform(post("/bet/place").sessionAttr("username", "a")
          .param("action", "RAISE").param("betAmount", amount))
          .andExpect(status().isOk())
          .andExpect(content().string(containsString("上乗せ額を整数で入力してください")));
    }
    verify(gameService, never()).takeAction(any(), any(), anyInt());

    givenRejected("a", "RAISE", 5, "レイズ上乗せは10枚以上必要です");
    mockMvc.perform(post("/bet/place").sessionAttr("username", "a")
        .param("action", "RAISE").param("betAmount", "5"))
        .andExpect(content().string(containsString("レイズ上乗せは10枚以上必要です")))
        .andExpect(content().string(containsString("name=\"action\" value=\"RAISE\" checked")))
        .andExpect(content().string(containsString("value=\"5\"")));
  }

  @Test
  void 対戦が始まっていなければベットを実行せず対戦テーブルへ戻す() throws Exception {
    when(gameService.isStarted()).thenReturn(false);

    mockMvc.perform(post("/bet/place").sessionAttr("username", "a").param("action", "CALL"))
        .andExpect(redirectedUrl("/tables"));
  }
}
