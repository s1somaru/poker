package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.BetResult;

public class BetProcessTest {

  // Issue #16 AC1
  @Test
  void 最高額が0の場合はコールをチェックとして扱う() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));

    BetResult result = service.processBet("a", "CALL", 0);

    assertTrue(result.accepted());
    assertEquals("CHECK", result.action());
    assertEquals(1000, service.getChipBalance("a"));
  }

  // Issue #16 AC2
  @Test
  void 最高額が0の場合は上乗せ50でレイズできる() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));

    BetResult result = service.processBet("a", "RAISE", 50);

    assertTrue(result.accepted());
    assertEquals(950, service.getChipBalance("a"));
    assertEquals(50, service.getHighestStageBet());
  }

  // Issue #16 AC3
  @Test
  void bはaが50をレイズした額にコールできる() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));
    service.processBet("a", "RAISE", 50);

    BetResult result = service.processBet("b", "CALL", 0);

    assertTrue(result.accepted());
    assertEquals(950, service.getChipBalance("b"));
    assertEquals(50, service.getStageBetAmount("b"));
  }

  // Issue #16 AC4
  @Test
  void aは最高額との差30だけをコールで支払える() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));
    service.processBet("a", "RAISE", 50);
    service.processBet("b", "RAISE", 30);

    BetResult result = service.processBet("a", "CALL", 0);

    assertTrue(result.accepted());
    assertEquals(920, service.getChipBalance("a"));
    assertEquals(80, service.getStageBetAmount("a"));
  }

  // Issue #16 AC5
  @Test
  void 必要額が残高より多いレイズは拒否される() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));
    service.processBet("a", "RAISE", 950);

    BetResult result = service.processBet("b", "RAISE", 100);

    assertFalse(result.accepted());
    assertEquals("残高が不足しています", result.rejectionReason());
    assertEquals(1000, service.getChipBalance("b"));
    assertEquals(0, service.getStageBetAmount("b"));
  }

  // Issue #16 AC6
  @Test
  void レイズ上乗せが10未満なら拒否される() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));

    BetResult result = service.processBet("a", "RAISE", 5);

    assertFalse(result.accepted());
    assertEquals("レイズ上乗せは10枚以上必要です", result.rejectionReason());
    assertEquals(1000, service.getChipBalance("a"));
  }

  // Issue #16 AC7
  @Test
  void 段階別額と対戦全体額を参加者ごとに取得できる() {
    GameService service = new GameService();
    service.start(List.of("a", "b", "c", "d"));
    service.processBet("a", "RAISE", 50);
    service.processBet("b", "RAISE", 30);
    service.processBet("a", "CALL", 0);

    assertEquals(80, service.getStageBetAmount("a"));
    assertEquals(80, service.getTotalBetAmount("a"));
    assertEquals(80, service.getStageBetAmount("b"));
    assertEquals(80, service.getTotalBetAmount("b"));
    assertEquals(80, service.getHighestStageBet());
    assertEquals(160, service.getStageBetTotal());
  }

  @Test
  void 対戦開始前はベットできない() {
    GameService service = new GameService();

    BetResult result = service.processBet("a", "CALL", 0);

    assertFalse(result.accepted());
  }
}
