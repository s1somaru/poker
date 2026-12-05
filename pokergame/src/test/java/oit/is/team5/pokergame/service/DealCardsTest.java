package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.PlayerHand;

class DealCardsTest {

  @Test
  void 対戦開始時に各プレイヤーへ重複なく2枚ずつ配られる() {
    // 乱数の種を固定し、テストのたびに同じ順番でカードが混ざるようにする。
    GameService service = new GameService(new DeckService(new Random(42)));
    List<String> participants = List.of("a", "b", "c", "d");

    boolean started = service.start(participants);

    List<PlayerHand> hands = service.getPlayerHands();
    assertTrue(started);
    assertEquals(participants, hands.stream().map(PlayerHand::playerName).toList());
    assertTrue(hands.stream().allMatch(hand -> hand.cards().size() == 2));
    // 4人に2枚ずつ配った合計8枚に、同じカードがないことを確認する。
    assertEquals(8, new HashSet<>(hands.stream()
        .flatMap(hand -> hand.cards().stream())
        .toList()).size());
  }

  @Test
  void 配られた手札は対戦中にGameServiceから取得できる() {
    GameService service = new GameService(new DeckService(new Random(42)));
    service.start(List.of("a", "b", "c", "d"));

    // 同じ対戦中に何度取得しても、手札が保持されていることを確認する。
    List<PlayerHand> firstRead = service.getPlayerHands();
    List<PlayerHand> secondRead = service.getPlayerHands();

    assertEquals(firstRead, secondRead);
  }
}
