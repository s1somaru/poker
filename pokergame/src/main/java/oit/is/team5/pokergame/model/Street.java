package oit.is.team5.pokergame.model;

/** テキサスホールデムの対戦段階と公開する共通カードの枚数。 */
public enum Street {
  PREFLOP(0),
  FLOP(3),
  TURN(4),
  RIVER(5);

  private final int visibleCardCount;

  Street(int visibleCardCount) {
    this.visibleCardCount = visibleCardCount;
  }

  /** 現在の段階で公開される共通カードの枚数を返す。 */
  public int getVisibleCardCount() {
    return visibleCardCount;
  }

  public int visibleCardCount() {
    return visibleCardCount;
  }
}
