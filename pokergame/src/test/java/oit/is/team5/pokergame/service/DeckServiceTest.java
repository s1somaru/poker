package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.Card;

/**
 * DeckService のテスト。
 * 画面や Spring を使わないので、new DeckService() で直接作って確かめている。
 */
class DeckServiceTest {

  // Issue #11 AC1：デッキを生成すると52枚である
  @Test
  void デッキを生成すると52枚である() {
    DeckService service = new DeckService();

    List<Card> deck = service.createDeck();

    // リストの長さ（カードの枚数）が52であることを確認する
    assertEquals(52, deck.size());
  }

  // Issue #11 AC1：52枚の中身が正しいかも確認する
  @Test
  void デッキの52枚はすべて違うカードで各マーク13枚ずつある() {
    DeckService service = new DeckService();

    List<Card> deck = service.createDeck();

    // HashSet は同じものを1つにまとめる。重複がなければ52のままになる
    assertEquals(52, new HashSet<>(deck).size());

    // マークごとに枚数を数えて、どれも13枚であることを確認する
    for (Card.Suit suit : Card.Suit.values()) {
      long count = deck.stream().filter(card -> card.suit() == suit).count();
      assertEquals(13, count);
    }
  }

  // Issue #11 AC2：シャッフルすると順序がランダム化される
  @Test
  void シャッフルするとデッキの順序がランダム化される() {
    // 乱数のシードを42に固定して、何回実行しても同じ結果になるようにする
    DeckService service = new DeckService(new Random(42));
    List<Card> deck = service.createDeck();

    List<Card> shuffled = service.shuffle(deck);

    // シャッフル前とシャッフル後で、並び順が違うことを確認する
    assertNotEquals(deck, shuffled);
  }

  // Issue #11 AC2：シャッフルしてもカードが壊れていないかを確認する
  @Test
  void シャッフルしても同じ52枚がそろっていて元のデッキは変わらない() {
    DeckService service = new DeckService(new Random(42));
    List<Card> deck = service.createDeck();
    // シャッフル前の順番を、比べるために保存しておく
    List<Card> original = List.copyOf(deck);

    List<Card> shuffled = service.shuffle(deck);

    // 枚数が52のまま変わっていない
    assertEquals(52, shuffled.size());
    // 並び順は無視して、同じカードがそろっている（なくなったり増えたりしていない）
    assertEquals(new HashSet<>(deck), new HashSet<>(shuffled));
    // 元のデッキの並び順は変わっていない（コピーを混ぜているため）
    assertEquals(original, deck);
  }
}
