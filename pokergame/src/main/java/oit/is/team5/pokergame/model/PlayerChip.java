package oit.is.team5.pokergame.model;

/**
 * 対戦中にプレイヤーが持っているチップの残高。
 */
public record PlayerChip(String playerName, int balance) {

  public PlayerChip {
    if (balance < 0) {
      throw new IllegalArgumentException("チップ残高は0以上である必要があります");
    }
  }
}
