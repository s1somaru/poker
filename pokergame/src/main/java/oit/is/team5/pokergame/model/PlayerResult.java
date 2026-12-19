package oit.is.team5.pokergame.model;

import oit.is.team5.pokergame.service.HandEvaluator.HandRank;

/**
 * 勝敗判定の、参加者1人分の結果。
 *
 * @param playerName 参加者名
 * @param handRank   その参加者の一番強い役
 * @param winner     勝者ならtrue。引き分けの場合は、2人以上がtrueになる
 */
public record PlayerResult(String playerName, HandRank handRank, boolean winner) {
}
