package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.PlayerChip;

public class ChipInitTest {

  // Issue #14 AC1
  @Test
  void 対戦開始時に4人全員へ初期チップが与えられる() {
    GameService service = new GameService();

    assertTrue(service.start(List.of("a", "b", "c", "d")));

    List<PlayerChip> chips = service.getPlayerChips();
    assertEquals(List.of("a", "b", "c", "d"),
        chips.stream().map(PlayerChip::playerName).toList());
    for (PlayerChip chip : chips) {
      assertEquals(GameService.INITIAL_CHIPS, chip.balance());
    }
  }

  // Issue #14 AC2
  @Test
  void 対戦開始後にGameServiceから利用者のチップ残高を取得できる() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));

    assertEquals(1000, service.getChipBalance("b"));
  }

  @Test
  void 対戦開始前はチップ残高の一覧が空である() {
    GameService service = new GameService();

    assertTrue(service.getPlayerChips().isEmpty());
  }

  @Test
  void 参加者が3人で開始に失敗した場合はチップが与えられない() {
    GameService service = new GameService();

    assertFalse(service.start(List.of("a", "b", "c")));

    assertTrue(service.getPlayerChips().isEmpty());
  }

  @Test
  void 参加者ではない名前を指定すると残高を取得できない() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));

    assertThrows(IllegalArgumentException.class, () -> service.getChipBalance("x"));
  }
}
