package oit.is.team5.pokergame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.Card.Suit;
import oit.is.team5.pokergame.model.PlayerChip;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.service.GameService;

// アプリ本体はSpring Securityを使っていないため、HomeControllerTestと同じくフィルタを外す。
@WebMvcTest(GameController.class)
@AutoConfigureMockMvc(addFilters = false)
class GameControllerTest {

  @Autowired
  MockMvc mockMvc;

  // GameService は偽物（モック）にして、返す値をテストの中で決める。
  // 手札を決まったカードにできるので、「自分の手札だけが表示される」をはっきり確かめられる。
  @MockitoBean
  GameService gameService;

  /** 4人で対戦が始まっている状態を、GameService の偽物に設定する */
  private void 対戦開始済みにする() {
    when(gameService.isStarted()).thenReturn(true);
    when(gameService.getRoundState()).thenReturn(new RoundState(1, "akari"));
    when(gameService.getPlayerChips()).thenReturn(List.of(
        new PlayerChip("akari", 1000),
        new PlayerChip("bob", 1000),
        new PlayerChip("carol", 1000),
        new PlayerChip("dave", 1000)));
    when(gameService.getPlayerHands()).thenReturn(List.of(
        new PlayerHand("akari", List.of(new Card(Suit.SPADE, 14), new Card(Suit.SPADE, 13))),
        new PlayerHand("bob", List.of(new Card(Suit.HEART, 10), new Card(Suit.HEART, 11))),
        new PlayerHand("carol", List.of(new Card(Suit.DIAMOND, 2), new Card(Suit.DIAMOND, 3))),
        new PlayerHand("dave", List.of(new Card(Suit.CLUB, 12), new Card(Suit.CLUB, 9)))));
  }

  // Issue #30 AC1
  @Test
  void 対戦開始済みなら対戦画面に対戦中と参加者4人の名前が表示される() throws Exception {
    対戦開始済みにする();

    mockMvc.perform(get("/game").sessionAttr("username", "akari"))
        .andExpect(status().isOk())
        .andExpect(view().name("game"))
        .andExpect(content().string(containsString("対戦中")))
        .andExpect(content().string(containsString("akari")))
        .andExpect(content().string(containsString("bob")))
        .andExpect(content().string(containsString("carol")))
        .andExpect(content().string(containsString("dave")));
  }

  // Issue #30 AC2
  @Test
  void 対戦が始まっていなければ対戦テーブル画面へ戻される() throws Exception {
    when(gameService.isStarted()).thenReturn(false);

    mockMvc.perform(get("/game").sessionAttr("username", "akari"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/tables"));
  }

  // Issue #30 AC3
  @Test
  void 対戦画面にラウンド番号と行動中の参加者が表示される() throws Exception {
    対戦開始済みにする();

    mockMvc.perform(get("/game").sessionAttr("username", "akari"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("ラウンド：1")))
        .andExpect(content().string(containsString("行動中：akari")));
  }

  // Issue #30 AC4
  @Test
  void 対戦画面に参加者4人それぞれのチップ残高が表示される() throws Exception {
    対戦開始済みにする();

    mockMvc.perform(get("/game").sessionAttr("username", "akari"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("akari：1000チップ")))
        .andExpect(content().string(containsString("bob：1000チップ")))
        .andExpect(content().string(containsString("carol：1000チップ")))
        .andExpect(content().string(containsString("dave：1000チップ")));
  }

  // Issue #30 AC5
  @Test
  void 自分の手札2枚だけが表示されほかの参加者の手札は表示されない() throws Exception {
    対戦開始済みにする();

    // bob としてログインしている状態で開く
    mockMvc.perform(get("/game").sessionAttr("username", "bob"))
        .andExpect(status().isOk())
        // bob の手札（♥10、♥J）は表示される
        .andExpect(content().string(containsString("♥10")))
        .andExpect(content().string(containsString("♥J")))
        // ほかの3人の手札は表示されない
        .andExpect(content().string(not(containsString("♠A"))))
        .andExpect(content().string(not(containsString("♠K"))))
        .andExpect(content().string(not(containsString("♦2"))))
        .andExpect(content().string(not(containsString("♦3"))))
        .andExpect(content().string(not(containsString("♣Q"))))
        .andExpect(content().string(not(containsString("♣9"))));
  }
}
