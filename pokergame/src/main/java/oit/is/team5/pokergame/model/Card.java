package oit.is.team5.pokergame.model;

/**
 * トランプのカード1枚を表すクラス。
 *
 * record（レコード）で作っているため、次のものが自動で用意される。
 * - コンストラクタ：new Card(Card.Suit.SPADE, 14) のように作れる
 * - 値の取り出し：card.suit()、card.rank() で中身を取り出せる
 * - equals：マークと数字が同じなら「同じカード」と判定される
 *   （テストで「52枚がすべて違うカードか」を確かめるのに使っている）
 *
 * rank（数字）は 2〜14 で表す。11=J、12=Q、13=K、14=A。
 * A を一番大きい 14 にしておくと、役判定（#18）で強さを数字の大小で比べられる。
 */
public record Card(Suit suit, int rank) {

  /** 一番小さい数字（2） */
  public static final int MIN_RANK = 2;

  /** 一番大きい数字（14 = A） */
  public static final int MAX_RANK = 14;

  /**
   * カードのマーク。
   * enum（列挙型）なので、この4種類以外の値は作れない。
   */
  public enum Suit {
    SPADE("♠"),
    HEART("♥"),
    DIAMOND("♦"),
    CLUB("♣");

    /** 画面に表示するときの記号 */
    private final String symbol;

    /** それぞれのマークに記号を結びつける（SPADE なら "♠"） */
    Suit(String symbol) {
      this.symbol = symbol;
    }

    /** マークの記号を返す */
    public String getSymbol() {
      return symbol;
    }
  }

  /**
   * カードを「♠A」「♥10」のような文字列にする。
   * マークの記号と、数字の表記（rankLabel）をつなげている。
   */
  @Override
  public String toString() {
    return suit.getSymbol() + rankLabel();
  }

  /**
   * 数字を表示用の文字にする。
   * 11〜14 は J・Q・K・A に置き換え、それ以外（2〜10）はそのまま数字にする。
   */
  private String rankLabel() {
    return switch (rank) {
      case 11 -> "J";
      case 12 -> "Q";
      case 13 -> "K";
      case 14 -> "A";
      default -> String.valueOf(rank);
    };
  }
}
