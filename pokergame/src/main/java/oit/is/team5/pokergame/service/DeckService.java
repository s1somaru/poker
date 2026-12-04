package oit.is.team5.pokergame.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Service;

import oit.is.team5.pokergame.model.Card;

/**
 * 52枚のデッキ（山札）を作り、シャッフルするクラス。
 *
 * @Service を付けているので、Spring がこのクラスを1つ作って管理する。
 * ほかのクラス（#12 の GameService など）は、コンストラクタの引数で受け取って使える。
 */
@Service
public class DeckService {

  /** シャッフルに使う乱数 */
  private final Random random;

  /**
   * アプリで使うコンストラクタ。
   * new Random() は毎回違う乱数を出すので、シャッフルするたびに違う順番になる。
   * Spring はこの引数なしのコンストラクタを使ってクラスを作る。
   */
  public DeckService() {
    this(new Random());
  }

  /**
   * テスト用のコンストラクタ。
   * new Random(42) のように同じ数（シード）を渡すと、毎回同じ順番に混ざるので、
   * テストの結果が実行のたびに変わらない。
   * public を付けていないので、同じパッケージ（service）のテストからだけ使える。
   */
  DeckService(Random random) {
    this.random = random;
  }

  /**
   * 52枚のデッキを作る。
   * マーク（♠♥♦♣）ごとに、数字 2〜14（2〜A）のカードを1枚ずつ作って並べる。
   * 4マーク × 13種類 = 52枚。並び順は「♠2, ♠3, …, ♠A, ♥2, …」になる。
   */
  public List<Card> createDeck() {
    List<Card> deck = new ArrayList<>();
    // 外側のループ：4つのマークを順番に取り出す
    for (Card.Suit suit : Card.Suit.values()) {
      // 内側のループ：そのマークで 2〜14 のカードを作ってデッキに足す
      for (int rank = Card.MIN_RANK; rank <= Card.MAX_RANK; rank++) {
        deck.add(new Card(suit, rank));
      }
    }
    return deck;
  }

  /**
   * デッキの順番を混ぜる。
   * 渡されたデッキを直接混ぜると呼び出し元のリストまで変わってしまうので、
   * まずコピーを作り、そのコピーを混ぜて返す。
   */
  public List<Card> shuffle(List<Card> deck) {
    // 元のデッキをコピーする
    List<Card> shuffled = new ArrayList<>(deck);
    // Java 標準の Collections.shuffle で、コピーの順番をランダムに入れ替える
    Collections.shuffle(shuffled, random);
    return shuffled;
  }
}
