package oit.is.team5.pokergame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import oit.is.team5.pokergame.service.DeckService;
import oit.is.team5.pokergame.service.GameService;
import oit.is.team5.pokergame.service.TableService;

// アプリ本体はSpring Securityを使っていないため、HomeControllerTestと同じくフィルタを外す。
@WebMvcTest(TableController.class)
@AutoConfigureMockMvc(addFilters = false)
// WebMvcTestは必要な部品だけを読み込むため、GameServiceが使うDeckServiceも登録する。
@Import({ TableService.class, GameService.class, DeckService.class })
class TableControllerTest {

  @Autowired
  MockMvc mockMvc;

  @Autowired
  TableService tableService;

  @Autowired
  GameService gameService;

  @BeforeEach
  void clearParticipants() {
    tableService.clear();
  }

  // AC1
  @Test
  void 対戦テーブルを開くと4人分の席情報と参加人数が表示される() throws Exception {
    mockMvc.perform(get("/tables"))
        .andExpect(status().isOk())
        .andExpect(view().name("table-lobby"))
        .andExpect(content().string(containsString("席1：空席")))
        .andExpect(content().string(containsString("席2：空席")))
        .andExpect(content().string(containsString("席3：空席")))
        .andExpect(content().string(containsString("席4：空席")))
        .andExpect(content().string(containsString("参加人数：0 / 4")));
  }

  // AC2
  @Test
  void 参加人数が3人以下なら待機中と表示される() throws Exception {
    mockMvc.perform(get("/tables"))
        .andExpect(status().isOk())
        .andExpect(model().attribute("waiting", true))
        .andExpect(content().string(containsString("4人揃うまで待機中")));
  }

  // Issue #9 AC1
  @Test
  void 参加者が4人揃うと開始可能と表示され判定も準備完了になる() throws Exception {
    tableService.join("a");
    tableService.join("b");
    tableService.join("c");
    tableService.join("d");

    mockMvc.perform(get("/tables"))
        .andExpect(status().isOk())
        .andExpect(model().attribute("ready", true))
        .andExpect(content().string(containsString("対戦開始可能")));
  }

  // Issue #9 AC1、Issue #10 AC1
  // 対戦の開始状態がほかのテストに残らないよう、終了後にコンテキストを作り直す。
  @Test
  @DirtiesContext
  void 参加者が4人揃った状態で開始を試みると対戦が開始されテーブルへリダイレクトする() throws Exception {
    tableService.join("a");
    tableService.join("b");
    tableService.join("c");
    tableService.join("d");

    mockMvc.perform(post("/tables/start"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/tables"));

    assertTrue(gameService.isStarted());
  }

  // Issue #9 AC2
  @Test
  void 参加者が4人未満で開始を試みると開始せず警告を表示する() throws Exception {
    tableService.join("a");
    tableService.join("b");
    tableService.join("c");

    mockMvc.perform(post("/tables/start"))
        .andExpect(status().isOk())
        .andExpect(view().name("table-lobby"))
        .andExpect(model().attribute("ready", false))
        .andExpect(content().string(containsString("4人揃っていないため対戦を開始できません")));

    assertFalse(gameService.isStarted());
  }

  // Issue #8 AC1
  @Test
  void ログイン利用者が参加ボタンを押すと参加者一覧へ追加される() throws Exception {
    mockMvc.perform(post("/tables/join").sessionAttr("username", "akari"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/tables"));

    mockMvc.perform(get("/tables"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("席1：akari")))
        .andExpect(content().string(containsString("参加人数：1 / 4")));
  }

  // Issue #8 AC2
  @Test
  void 同じ利用者が重複参加するとエラーを表示する() throws Exception {
    tableService.join("akari");

    mockMvc.perform(post("/tables/join").sessionAttr("username", "akari"))
        .andExpect(status().isOk())
        .andExpect(view().name("table-lobby"))
        .andExpect(content().string(containsString("すでにこの席へ参加しています")))
        .andExpect(content().string(containsString("席1：akari")));
  }
}
