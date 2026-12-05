package oit.is.team5.pokergame.model;

import java.util.List;

/**
 * 対戦中にプレイヤーが保持する手札。
 */
public record PlayerHand(String playerName, List<Card> cards) {

  public PlayerHand {
    // 受け取ったリストをコピーし、あとから元のリストが変わっても手札は変わらないようにする。
    cards = List.copyOf(cards);
    if (cards.size() != 2) {
      throw new IllegalArgumentException("手札は2枚である必要があります");
    }
  }
}
