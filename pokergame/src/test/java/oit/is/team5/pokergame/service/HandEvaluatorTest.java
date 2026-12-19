package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.PlayerResult;
import oit.is.team5.pokergame.service.HandEvaluator.HandRank;
import oit.is.team5.pokergame.service.HandEvaluator.HandValue;

class HandEvaluatorTest {

  private final HandEvaluator evaluator = new HandEvaluator();

  /**
   * 「S14 H10」のような文字列からカードの一覧を作る。
   * 先頭の文字がマーク（S=♠、H=♥、D=♦、C=♣）、残りが数字（11=J、12=Q、13=K、14=A）を表す。
   */
  private List<Card> cards(String text) {
    List<Card> cards = new ArrayList<>();
    for (String token : text.split(" ")) {
      Card.Suit suit = switch (token.charAt(0)) {
        case 'S' -> Card.Suit.SPADE;
        case 'H' -> Card.Suit.HEART;
        case 'D' -> Card.Suit.DIAMOND;
        case 'C' -> Card.Suit.CLUB;
        default -> throw new IllegalArgumentException("マークが正しくありません: " + token);
      };
      cards.add(new Card(suit, Integer.parseInt(token.substring(1))));
    }
    return cards;
  }

  /** 役の種類と、比べる数字の順番の両方を確かめる。 */
  private void assertHand(HandRank rank, List<Integer> numbers, String text) {
    assertEquals(new HandValue(rank, numbers), evaluator.evaluate(cards(text)), text);
  }

  /** a と b の2人で勝敗を決め、勝者の名前だけを返す。 */
  private List<String> winners(String handA, String handB, String community) {
    return evaluator.judge(
        List.of(new PlayerHand("a", cards(handA)), new PlayerHand("b", cards(handB))),
        cards(community)).stream()
        .filter(PlayerResult::winner)
        .map(PlayerResult::playerName)
        .toList();
  }

  // AC1
  @Test
  void 九種類の役を判定できる() {
    assertHand(HandRank.HIGH_CARD, List.of(14, 12, 9, 5, 3), "S14 H12 D9 C5 S3");
    assertHand(HandRank.ONE_PAIR, List.of(13, 14, 9, 4), "S13 H13 D14 C9 S4");
    assertHand(HandRank.TWO_PAIR, List.of(10, 4, 13), "S10 H10 D4 C4 S13");
    assertHand(HandRank.THREE_OF_A_KIND, List.of(7, 13, 2), "S7 H7 D7 C13 S2");
    assertHand(HandRank.STRAIGHT, List.of(9), "S5 H6 D7 C8 S9");
    assertHand(HandRank.FLUSH, List.of(14, 11, 8, 6, 2), "H14 H11 H8 H6 H2");
    assertHand(HandRank.FULL_HOUSE, List.of(3, 12), "S3 H3 D3 C12 S12");
    assertHand(HandRank.FOUR_OF_A_KIND, List.of(6, 14), "S6 H6 D6 C6 S14");
    assertHand(HandRank.STRAIGHT_FLUSH, List.of(13), "C9 C10 C11 C12 C13");
  }

  // AC1
  @Test
  void 十からAのストレートフラッシュもストレートフラッシュと判定する() {
    assertHand(HandRank.STRAIGHT_FLUSH, List.of(14), "S10 S11 S12 S13 S14");
  }

  // AC1
  @Test
  void 七枚から一番強い五枚を選ぶ() {
    // ペアが3組：強い2組（KとQ）を使い、残りの1枚は2ではなくAになる。
    assertHand(HandRank.TWO_PAIR, List.of(13, 12, 14), "S13 H13 D12 C12 S2 H2 D14");
    // スリーカードが2組：大きいほうを3枚、小さいほうを2枚使ったフルハウスになる。
    assertHand(HandRank.FULL_HOUSE, List.of(9, 5), "S9 H9 D9 C5 S5 H5 D14");
    // 7枚続いている場合：一番大きい5枚を使う。
    assertHand(HandRank.STRAIGHT, List.of(10), "S4 H5 D6 C7 S8 H9 D10");
    // 同じマークが6枚ある場合：大きい5枚を使う。
    assertHand(HandRank.FLUSH, List.of(14, 12, 10, 8, 6), "H4 H6 H8 H10 H12 H14 S2");
    // ストレートと、別のマークが混ざったフラッシュがあっても、ストレートフラッシュとは判定しない。
    assertHand(HandRank.FLUSH, List.of(13, 9, 7, 6, 5), "H5 H6 H7 S8 H9 H13 D2");
  }

  // AC1
  @Test
  void Aから5はAを1として扱う一番弱いストレートになる() {
    assertHand(HandRank.STRAIGHT, List.of(5), "S14 H2 D3 C4 S5");
    assertHand(HandRank.STRAIGHT_FLUSH, List.of(5), "D14 D2 D3 D4 D5");
    // 6もあれば、A-2-3-4-5より強い2-3-4-5-6を選ぶ。
    assertHand(HandRank.STRAIGHT, List.of(6), "S14 H2 D3 C4 S5 H6 D13");

    assertTrue(evaluator.evaluate(cards("S14 H2 D3 C4 S5"))
        .compareTo(evaluator.evaluate(cards("S2 H3 D4 C5 S6"))) < 0);
  }

  // AC1
  @Test
  void Aをまたぐ並びはストレートにならない() {
    assertHand(HandRank.HIGH_CARD, List.of(14, 13, 12, 3, 2), "S12 H13 D14 C2 S3");
  }

  // AC1：役ナビ（#48）で、共通カードが3枚や4枚のときにも使う。
  @Test
  void 五枚から七枚以外は判定できない() {
    assertHand(HandRank.ONE_PAIR, List.of(8, 14, 13, 10), "S8 H8 D14 C13 S10 H3");

    assertThrows(IllegalArgumentException.class,
        () -> evaluator.evaluate(cards("S2 H3 D4 C5")));
    assertThrows(IllegalArgumentException.class,
        () -> evaluator.evaluate(cards("S2 H3 D4 C5 S6 H7 D8 C9")));
  }

  // AC2
  @Test
  void フラッシュとストレートの両方を作れるならフラッシュになる() {
    // ストレートは 5-6-7-8-9、フラッシュは♥の K-9-7-5-2 で、別々の5枚になる。
    assertHand(HandRank.FLUSH, List.of(13, 9, 7, 5, 2), "H2 H5 H7 H9 H13 S6 C8");
  }

  // AC3
  @Test
  void 役の種類が違えば強い役の参加者が勝者になる() {
    // a はAのワンペア、b は2と3のツーペア。数字が小さくても、役の強いbが勝つ。
    List<PlayerResult> results = evaluator.judge(
        List.of(new PlayerHand("a", cards("S14 H14")), new PlayerHand("b", cards("S2 H3"))),
        cards("D2 C3 S9 H11 D13"));

    assertEquals(List.of(
        new PlayerResult("a", HandRank.ONE_PAIR, false),
        new PlayerResult("b", HandRank.TWO_PAIR, true)), results);
  }

  // AC4
  @Test
  void 役の種類が同じなら役を作るカードの数字で比べる() {
    // 10のペアとAのa、JのペアのbではJのペアが勝つ。残りのAは先に比べない。
    assertEquals(List.of("b"), winners("S10 S14", "H11 C2", "H10 D11 C4 S6 H8"));
    // フルハウスは、ペアではなく3枚のほうの数字を先に比べる。
    assertEquals(List.of("b"), winners("S4 H14", "S9 C2", "D4 C4 H9 D9 S14"));
  }

  // AC4
  @Test
  void 役を作るカードの数字も同じなら残りのカードの数字で比べる() {
    // どちらもKのペア。残りの一番大きい数字は、aがA、bがQなので、aが勝つ。
    assertEquals(List.of("a"), winners("S13 S14", "H13 H12", "D13 C9 S7 H4 D2"));
  }

  // AC5
  @Test
  void 一番強い五枚の数字がすべて同じなら引き分けになる() {
    // 共通カードの 10-J-Q-K-A が2人とも一番強い。
    assertEquals(List.of("a", "b"), winners("S2 H3", "D4 C5", "S10 H11 D12 C13 S14"));
    // 2人ともAのペアで、残りもK・Q・9になる。使わない6枚目と7枚目の違いは関係ない。
    assertEquals(List.of("a", "b"), winners("S14 H3", "H14 D5", "D14 C13 S12 H9 C2"));
  }

  // AC5
  @Test
  void 三人以上でも一番強い参加者だけが勝者になる() {
    // a と c がAのペアで引き分け、b はKのペア、d はハイカードで負ける。
    List<PlayerResult> results = evaluator.judge(
        List.of(
            new PlayerHand("a", cards("S14 H3")),
            new PlayerHand("b", cards("S13 H4")),
            new PlayerHand("c", cards("H14 D3")),
            new PlayerHand("d", cards("S6 H5"))),
        cards("D14 C13 S11 H9 C2"));

    assertEquals(List.of(true, false, true, false),
        results.stream().map(PlayerResult::winner).toList());
  }
}
