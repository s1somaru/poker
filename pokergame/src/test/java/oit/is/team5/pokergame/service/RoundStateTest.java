package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

public class RoundStateTest {

  // Issue #13 AC1
  @Test
  void 対戦開始後にGameServiceからラウンド番号を取得できる() {
    GameService service = new GameService();

    service.start(List.of("a", "b", "c", "d"));

    assertEquals(1, service.getRoundState().roundNumber());
  }

  // Issue #13 AC2
  @Test
  void 対戦開始後にGameServiceから行動中の利用者を取得できる() {
    GameService service = new GameService();

    service.start(List.of("a", "b", "c", "d"));

    assertEquals("a", service.getRoundState().currentPlayer());
  }

  @Test
  void 対戦開始前はラウンド状態が存在しない() {
    GameService service = new GameService();

    assertNull(service.getRoundState());
  }

}
