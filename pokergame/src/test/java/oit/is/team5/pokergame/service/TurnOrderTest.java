package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.BetResult;

class TurnOrderTest {

  private GameService startedService() {
    GameService service = new GameService();
    assertTrue(service.start(List.of("a", "b", "c", "d")));
    return service;
  }

  // 行動が受け付けられることを確かめながら進める。
  private void act(GameService service, String playerName, String action, int raiseAmount) {
    BetResult result = service.takeAction(playerName, action, raiseAmount);
    assertTrue(result.accepted(), playerName + "の" + action + ": " + result.rejectionReason());
  }

  private String currentPlayer(GameService service) {
    return service.getRoundState().currentPlayer();
  }

  // Issue #41 AC1
  @Test
  void 行動すると次の参加者にターンが移る() {
    GameService service = startedService();

    act(service, "a", "CALL", 0);

    assertEquals("b", currentPlayer(service));
    assertEquals(1, service.getRoundNumber());
    assertFalse(service.isBettingClosed());
  }

  // Issue #41 AC2
  @Test
  void 行動中ではない参加者の行動は拒否される() {
    GameService service = startedService();
    act(service, "a", "CALL", 0);

    BetResult raise = service.takeAction("c", "RAISE", 50);
    BetResult fold = service.takeAction("d", "FOLD", 0);

    assertFalse(raise.accepted());
    assertEquals("あなたのターンではありません", raise.rejectionReason());
    assertFalse(fold.accepted());
    assertEquals("b", currentPlayer(service));
    assertEquals(GameService.INITIAL_CHIPS, service.getChipBalance("c"));
    assertEquals(List.of(), service.getFoldedPlayers());
  }

  // Issue #41 AC3
  @Test
  void 全員がチェックすると受付が終わる() {
    GameService service = startedService();
    act(service, "a", "CALL", 0);
    act(service, "b", "CHECK", 0);
    act(service, "c", "CALL", 0);
    assertFalse(service.isBettingClosed());

    act(service, "d", "CALL", 0);

    assertTrue(service.isBettingClosed());
  }

  // Issue #41 AC4
  @Test
  void レイズされると先に行動した参加者へもう一度順番が回る() {
    GameService service = startedService();
    act(service, "a", "CALL", 0);
    act(service, "b", "RAISE", 50);
    act(service, "c", "CALL", 0);
    act(service, "d", "CALL", 0);

    assertFalse(service.isBettingClosed());
    assertEquals("a", currentPlayer(service));

    act(service, "a", "CALL", 0);

    assertTrue(service.isBettingClosed());
    assertEquals(200, service.getStageBetTotal());
  }

  // Issue #41 AC5
  @Test
  void フォールドした参加者には順番が回らない() {
    GameService service = startedService();
    act(service, "a", "FOLD", 0);
    act(service, "b", "FOLD", 0);
    act(service, "c", "RAISE", 50);
    assertEquals("d", currentPlayer(service));

    act(service, "d", "CALL", 0);

    assertTrue(service.isBettingClosed());
  }

  @Test
  void レイズが続いてもフォールドした参加者を飛ばして回る() {
    GameService service = startedService();
    act(service, "a", "FOLD", 0);
    act(service, "b", "CALL", 0);
    act(service, "c", "RAISE", 50);
    act(service, "d", "RAISE", 50);

    assertEquals("b", currentPlayer(service));
    act(service, "b", "CALL", 0);
    assertEquals("c", currentPlayer(service));
    act(service, "c", "CALL", 0);

    assertTrue(service.isBettingClosed());
  }

  // Issue #41 AC6
  @Test
  void フォールドした参加者を取得できる() {
    GameService service = startedService();

    act(service, "a", "FOLD", 0);

    assertEquals(List.of("a"), service.getFoldedPlayers());
    assertEquals(GameService.INITIAL_CHIPS, service.getChipBalance("a"));
    assertEquals("b", currentPlayer(service));
  }

  @Test
  void 残りが1人になると受付が終わる() {
    GameService service = startedService();
    act(service, "a", "FOLD", 0);
    act(service, "b", "FOLD", 0);
    assertFalse(service.isBettingClosed());

    act(service, "c", "FOLD", 0);

    assertTrue(service.isBettingClosed());
  }

  @Test
  void 受付が終わったあとの行動は拒否される() {
    GameService service = startedService();
    for (String player : List.of("a", "b", "c", "d")) {
      act(service, player, "CALL", 0);
    }

    BetResult result = service.takeAction(currentPlayer(service), "RAISE", 50);

    assertFalse(result.accepted());
    assertEquals("ベットの受付は終了しています", result.rejectionReason());
    assertEquals(0, service.getStageBetTotal());
  }

  @Test
  void 同じ参加者が続けて行動してもチップは1回分しか減らない() {
    GameService service = startedService();
    act(service, "a", "RAISE", 50);

    BetResult second = service.takeAction("a", "RAISE", 50);

    assertFalse(second.accepted());
    assertEquals(950, service.getChipBalance("a"));
  }

  @Test
  void 拒否されたベットではターンが移らない() {
    GameService service = startedService();

    assertFalse(service.takeAction("a", "RAISE", 5).accepted());
    assertFalse(service.takeAction("a", "RAISE", 1001).accepted());
    assertFalse(service.takeAction("a", null, 0).accepted());

    assertEquals("a", currentPlayer(service));
    assertEquals(GameService.INITIAL_CHIPS, service.getChipBalance("a"));
  }

  @Test
  void 対戦開始前は行動できず参加者以外は例外になる() {
    assertFalse(new GameService().takeAction("a", "CALL", 0).accepted());

    GameService service = startedService();
    assertThrows(IllegalArgumentException.class, () -> service.takeAction("x", "CALL", 0));
  }
}
