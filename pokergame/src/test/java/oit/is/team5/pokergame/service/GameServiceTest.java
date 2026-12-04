package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class GameServiceTest {

  // Issue #10 AC1
  @Test
  void 参加者が4人なら対戦が開始される() {
    GameService service = new GameService();

    boolean result = service.start(List.of("a", "b", "c", "d"));

    assertTrue(result);
    assertTrue(service.isStarted());
  }

  // Issue #10 AC2
  @Test
  void 対戦を開始するとラウンド番号が1になり参加者4人が保持される() {
    GameService service = new GameService();

    service.start(List.of("a", "b", "c", "d"));

    assertEquals(1, service.getRoundNumber());
    assertEquals(List.of("a", "b", "c", "d"), service.getPlayers());
  }

  // Issue #10 AC1（失敗例）
  @Test
  void 参加者が3人なら対戦は開始されずラウンド情報も初期化されない() {
    GameService service = new GameService();

    boolean result = service.start(List.of("a", "b", "c"));

    assertFalse(result);
    assertFalse(service.isStarted());
    assertEquals(0, service.getRoundNumber());
    assertEquals(List.of(), service.getPlayers());
  }

  // Issue #10 AC2（開始済みの場合）
  @Test
  void 開始済みの対戦を再度開始しても初期化し直さない() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));

    boolean result = service.start(List.of("e", "f", "g", "h"));

    assertFalse(result);
    assertTrue(service.isStarted());
    assertEquals(1, service.getRoundNumber());
    assertEquals(List.of("a", "b", "c", "d"), service.getPlayers());
  }
}
