package oit.is.team5.pokergame.model;

/** ベット処理の利用者ごとの結果。 */
public record BetResult(
    String playerName,
    String action,
    int paidAmount,
    int stageBetAmount,
    int totalBetAmount,
    int remainingBalance,
    boolean accepted,
    String rejectionReason) {
}
