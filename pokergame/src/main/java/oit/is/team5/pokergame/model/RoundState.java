package oit.is.team5.pokergame.model;

/**
 * 進行中のラウンド番号と、現在行動中の利用者を表す。
 */
public record RoundState(int roundNumber, String currentPlayer) {
}
