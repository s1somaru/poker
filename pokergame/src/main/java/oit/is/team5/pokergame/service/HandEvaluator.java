package oit.is.team5.pokergame.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.PlayerResult;

/**
 * カードから役を判定し、参加者どうしの強さを比べて勝者を決める。
 */
@Service
public class HandEvaluator {

  /** 役を作るカードの枚数 */
  private static final int HAND_SIZE = 5;

  /** 判定できる最大の枚数（手札2枚＋共通カード5枚） */
  private static final int MAX_CARDS = 7;

  /**
   * 役の種類。弱い順に並べているので、compareTo で強さを比べられる。
   * ロイヤルストレートフラッシュは、ストレートフラッシュに含める。
   */
  public enum HandRank {
    HIGH_CARD("ハイカード"),
    ONE_PAIR("ワンペア"),
    TWO_PAIR("ツーペア"),
    THREE_OF_A_KIND("スリーカード"),
    STRAIGHT("ストレート"),
    FLUSH("フラッシュ"),
    FULL_HOUSE("フルハウス"),
    FOUR_OF_A_KIND("フォーカード"),
    STRAIGHT_FLUSH("ストレートフラッシュ");

    /** 画面に表示するときの名前 */
    private final String label;

    HandRank(String label) {
      this.label = label;
    }

    /** 役の日本語名を返す */
    public String getLabel() {
      return label;
    }
  }

  /**
   * 5枚の役の強さ。
   *
   * @param rank    役の種類
   * @param numbers 役の種類が同じときに、先頭から順に比べる数字。
   *                例：Kのワンペアで残りがA・9・4なら [13, 14, 9, 4]
   */
  public record HandValue(HandRank rank, List<Integer> numbers) implements Comparable<HandValue> {

    public HandValue {
      numbers = List.copyOf(numbers);
    }

    /** 自分のほうが強ければ正、弱ければ負、同じ強さなら0を返す。 */
    @Override
    public int compareTo(HandValue other) {
      // まず役の種類で比べる。
      int result = rank.compareTo(other.rank);
      // 役の種類が同じなら、違う数字が見つかるまで先頭から比べる。
      // 役の種類が同じなら、数字の個数も必ず同じになる。
      for (int i = 0; result == 0 && i < numbers.size(); i++) {
        result = Integer.compare(numbers.get(i), other.numbers.get(i));
      }
      return result;
    }
  }

  /**
   * カードから選べる5枚の組み合わせをすべて調べ、一番強い役を返す。7枚なら21通りになる。
   *
   * @param cards 5〜7枚のカード（手札と、公開されている共通カード）
   * @throws IllegalArgumentException 5〜7枚ではない場合
   */
  public HandValue evaluate(List<Card> cards) {
    if (cards.size() < HAND_SIZE || cards.size() > MAX_CARDS) {
      throw new IllegalArgumentException("役の判定には5〜7枚のカードが必要です: " + cards.size() + "枚");
    }
    return findBest(cards, 0, new ArrayList<>());
  }

  /**
   * 参加者全員の役を比べ、勝者を決める。一番強い役が同じ強さなら、その全員を勝者にする。
   * フォールドした参加者は、呼び出す側で除いておく。
   *
   * @param hands          比べる参加者の手札
   * @param communityCards 共通カード
   * @return 参加者ごとの結果（受け取った手札と同じ順）
   */
  public List<PlayerResult> judge(List<PlayerHand> hands, List<Card> communityCards) {
    // 参加者ごとに、手札と共通カードを合わせて役を判定する。同時に、一番強い役を覚えておく。
    List<HandValue> values = new ArrayList<>();
    HandValue best = null;
    for (PlayerHand hand : hands) {
      List<Card> cards = new ArrayList<>(hand.cards());
      cards.addAll(communityCards);
      HandValue value = evaluate(cards);
      values.add(value);
      best = stronger(best, value);
    }

    // 一番強い役と同じ強さの参加者を、勝者にする。
    List<PlayerResult> results = new ArrayList<>();
    for (int i = 0; i < hands.size(); i++) {
      HandValue value = values.get(i);
      results.add(new PlayerResult(
          hands.get(i).playerName(), value.rank(), value.compareTo(best) == 0));
    }
    return List.copyOf(results);
  }

  /**
   * start 番目以降のカードを1枚ずつ選び足し、5枚そろったら役を判定する。
   * 自分自身を呼び出すことで、すべての組み合わせを重複なく調べる。
   */
  private HandValue findBest(List<Card> cards, int start, List<Card> chosen) {
    if (chosen.size() == HAND_SIZE) {
      return evaluateFive(chosen);
    }
    HandValue best = null;
    // あと何枚必要かを考え、5枚に届かなくなる位置からは選ばない。
    int last = cards.size() - (HAND_SIZE - chosen.size());
    for (int i = start; i <= last; i++) {
      chosen.add(cards.get(i));
      best = stronger(best, findBest(cards, i + 1, chosen));
      // 選んだカードを戻し、次のカードを試す。
      chosen.remove(chosen.size() - 1);
    }
    return best;
  }

  /** 2つのうち強いほうを返す。best がまだない（null）場合は value を返す。 */
  private HandValue stronger(HandValue best, HandValue value) {
    return best == null || value.compareTo(best) > 0 ? value : best;
  }

  /** ちょうど5枚のカードの役を判定する。 */
  private HandValue evaluateFive(List<Card> cards) {
    // 数字ごとの枚数を数える。例：K K A 9 4 なら {13=2, 14=1, 9=1, 4=1}
    Map<Integer, Integer> counts = new HashMap<>();
    for (Card card : cards) {
      counts.merge(card.rank(), 1, Integer::sum);
    }

    // 枚数の多い順、同じ枚数なら数字の大きい順に並べる。
    // 役を作る数字が先、残りの数字が後になるので、そのまま比べる順番として使える。
    List<Integer> numbers = new ArrayList<>(counts.keySet());
    numbers.sort(Comparator.<Integer>comparingInt(counts::get)
        .thenComparing(Comparator.naturalOrder())
        .reversed());

    boolean flush = cards.stream().map(Card::suit).distinct().count() == 1;
    int straightHigh = findStraightHigh(numbers);
    // 一番多い数字の枚数（4ならフォーカード、3ならスリーカードかフルハウス）
    int most = counts.get(numbers.get(0));

    // 強い役から順に調べる。ストレートは、一番大きい数字だけで強さが決まる。
    if (flush && straightHigh > 0) {
      return new HandValue(HandRank.STRAIGHT_FLUSH, List.of(straightHigh));
    }
    if (most == 4) {
      return new HandValue(HandRank.FOUR_OF_A_KIND, numbers);
    }
    // 3枚の組があり、数字が2種類だけなら、残りの2枚はペアになっている。
    if (most == 3 && numbers.size() == 2) {
      return new HandValue(HandRank.FULL_HOUSE, numbers);
    }
    if (flush) {
      return new HandValue(HandRank.FLUSH, numbers);
    }
    if (straightHigh > 0) {
      return new HandValue(HandRank.STRAIGHT, List.of(straightHigh));
    }
    if (most == 3) {
      return new HandValue(HandRank.THREE_OF_A_KIND, numbers);
    }
    // ペアがある場合、数字が3種類ならペアが2組、4種類なら1組になる。
    if (most == 2) {
      return new HandValue(numbers.size() == 3 ? HandRank.TWO_PAIR : HandRank.ONE_PAIR, numbers);
    }
    return new HandValue(HandRank.HIGH_CARD, numbers);
  }

  /**
   * ストレートなら一番大きい数字を、ストレートでなければ0を返す。
   *
   * @param numbers 5枚に含まれる数字。5種類ある場合は、大きい順に並んでいる
   */
  private int findStraightHigh(List<Integer> numbers) {
    // 同じ数字が含まれていれば、ストレートにはならない。
    if (numbers.size() != HAND_SIZE) {
      return 0;
    }
    // A-2-3-4-5 では A を1として扱うので、一番大きい数字は5になる。
    if (numbers.equals(List.of(Card.MAX_RANK, 5, 4, 3, 2))) {
      return 5;
    }
    // 5種類の数字の最大と最小の差が4なら、連続している。
    return numbers.get(0) - numbers.get(HAND_SIZE - 1) == HAND_SIZE - 1 ? numbers.get(0) : 0;
  }
}
