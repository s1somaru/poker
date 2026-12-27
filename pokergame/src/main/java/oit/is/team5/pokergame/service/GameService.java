package oit.is.team5.pokergame.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import oit.is.team5.pokergame.model.BetResult;
import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.PlayerChip;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.model.Street;

/**
 * 対戦の開始、参加者の手札・チップ、ベット、ターン、共通カードを管理する。
 */
@Service
public class GameService {

  private static final int FIRST_ROUND_NUMBER = 1;

  /** 対戦開始時に各プレイヤーへ渡すチップの枚数。 */
  public static final int INITIAL_CHIPS = 1000;

  private boolean started = false;

  private RoundState roundState;

  private List<String> players = List.of();

  private List<PlayerHand> playerHands = List.of();

  private List<PlayerChip> playerChips = List.of();

  private Map<String, Integer> stageBetAmounts = Map.of();

  private Map<String, Integer> totalBetAmounts = Map.of();

  private int highestStageBet = 0;

  // 今の段階で1回以上行動した参加者。
  private List<String> actedPlayers = List.of();

  private List<String> foldedPlayers = List.of();

  private boolean bettingClosed = false;

  private final DeckService deckService;

  // 共通カード
  private List<Card> communityCards = List.of();

  // 現在のStreet
  private Street street = Street.PREFLOP;

  // Springがこのコンストラクタを使い、デッキを作るクラスを渡す。
  @Autowired
  public GameService(DeckService deckService) {
    this.deckService = deckService;
  }

  // テストで new GameService() と書けるよう、デッキを作るクラスもここで用意する。
  public GameService() {
    this(new DeckService());
  }

  /**
   * 参加者が4人揃っていれば対戦を開始し、ラウンド情報を初期化する。
   * 開始済みの場合は、進行中の対戦を失わないよう何も変更しない。
   *
   * @return この呼び出しで対戦を開始した場合はtrue
   */
  public synchronized boolean start(List<String> participants) {
    if (started || participants.size() != TableService.SEAT_COUNT) {
      return false;
    }

    // デッキを1つだけ作って混ぜる。このデッキから配るので、同じカードは重ならない。
    List<Card> shuffledDeck = deckService.shuffle(deckService.createDeck());
    List<PlayerHand> dealtHands = new ArrayList<>();
    // 参加者の順に、山札から連続した2枚を取り出す。
    for (int i = 0; i < participants.size(); i++) {
      int handStart = i * 2;
      dealtHands.add(new PlayerHand(
          participants.get(i), shuffledDeck.subList(handStart, handStart + 2)));
    }

    List<Card> dealtCommunityCards = List.copyOf(shuffledDeck.subList(
        participants.size() * 2, participants.size() * 2 + 5));

    // 参加者の順に、全員へ同じ枚数の初期チップを渡す。
    List<PlayerChip> initialChips = new ArrayList<>();
    for (String participant : participants) {
      initialChips.add(new PlayerChip(participant, INITIAL_CHIPS));
    }

    players = List.copyOf(participants);
    playerHands = List.copyOf(dealtHands);
    playerChips = List.copyOf(initialChips);
    communityCards = dealtCommunityCards;
    street = Street.PREFLOP;
    stageBetAmounts = Map.of();
    totalBetAmounts = Map.of();
    highestStageBet = 0;
    actedPlayers = List.of();
    foldedPlayers = List.of();
    bettingClosed = false;
    roundState = new RoundState(FIRST_ROUND_NUMBER, players.get(0));
    started = true;

    return true;
  }

  public synchronized boolean isStarted() {
    return started;
  }

  public synchronized int getRoundNumber() {
    return roundState == null ? 0 : roundState.roundNumber();
  }

  /**
   * 進行中のラウンド状態を返す。対戦開始前はnullを返す。
   */
  public synchronized RoundState getRoundState() {
    return roundState;
  }

  public synchronized List<String> getPlayers() {
    return players;
  }

  /**
   * 対戦開始時に配った手札を、参加者の順に返す。
   *
   * @return 外から書き換えられない手札の一覧
   */
  public synchronized List<PlayerHand> getPlayerHands() {
    return playerHands;
  }

  /** 各プレイヤーのチップ残高を、参加者の順に返す。 */
  public synchronized List<PlayerChip> getPlayerChips() {
    return playerChips;
  }

  /** 現在の対戦段階を返す。対戦開始前はプリフロップを返す。 */
  public synchronized Street getStreet() {
    return street;
  }

  /** テストなどで現在の対戦段階を直接設定する。 */
  public synchronized void setStreet(Street street) {
    this.street = street == null ? Street.PREFLOP : street;
  }

  /** 現在のストリートを設定する。 */
  public synchronized void setCurrentStreet(Street street) {
    setStreet(street);
  }

  /** 現在の段階で公開されている共通カードを配った順に返す。 */
  public synchronized List<Card> getCommunityCards() {
    if (!started) {
      return List.of();
    }
    int visibleCardCount = street.visibleCardCount();
    return List.copyOf(communityCards.subList(0, visibleCardCount));
  }

  /**
   * 指定したプレイヤーのチップ残高を返す。
   *
   * @throws IllegalArgumentException 対戦の参加者ではない名前を指定した場合
   */
  public synchronized int getChipBalance(String playerName) {
    for (PlayerChip chip : playerChips) {
      if (chip.playerName().equals(playerName)) {
        return chip.balance();
      }
    }
    throw new IllegalArgumentException("対戦の参加者ではありません: " + playerName);
  }

  /**
   * 行動中のプレイヤーの行動を処理し、次の参加者へターンを回す。
   * 順番の確認からターンの移動までを1回の呼び出しで行い、同じ行動が二重に処理されるのを防ぐ。
   * 行動が拒否された場合は、チップもターンも変わらない。
   *
   * @param action      CALL、CHECK、RAISE、FOLDのいずれか
   * @param raiseAmount レイズの上乗せ額。レイズ以外では使わない
   */
  public synchronized BetResult takeAction(String playerName, String action, int raiseAmount) {
    if (!started) {
      return rejectedBet(playerName, action, 0, "対戦が開始されていません");
    }
    int balance = getChipBalance(playerName);
    if (bettingClosed) {
      return rejectedBet(playerName, action, balance, "ベットの受付は終了しています");
    }
    if (!playerName.equals(roundState.currentPlayer())) {
      return rejectedBet(playerName, action, balance, "あなたのターンではありません");
    }

    BetResult result;
    if ("FOLD".equalsIgnoreCase(action)) {
      foldedPlayers = append(foldedPlayers, playerName);
      result = new BetResult(playerName, "FOLD", 0, getStageBetAmount(playerName),
          getTotalBetAmount(playerName), balance, true, null);
    } else {
      result = processBet(playerName, action, raiseAmount);
      if (!result.accepted()) {
        return result;
      }
    }

    if (!actedPlayers.contains(playerName)) {
      actedPlayers = append(actedPlayers, playerName);
    }
    if (isBettingSettled()) {
      bettingClosed = true;
    } else {
      roundState = new RoundState(roundState.roundNumber(), nextPlayerAfter(playerName));
    }
    return result;
  }

  // 残りが1人になったか、残っている全員が行動して出した額が最高額にそろっていればtrueを返す。
  private boolean isBettingSettled() {
    if (players.size() - foldedPlayers.size() == 1) {
      return true;
    }
    for (String player : players) {
      if (foldedPlayers.contains(player)) {
        continue;
      }
      if (!actedPlayers.contains(player) || getStageBetAmount(player) != highestStageBet) {
        return false;
      }
    }
    return true;
  }

  // 参加者の順に、フォールドしていない次の参加者を探す。最後の参加者の次は先頭に戻る。
  private String nextPlayerAfter(String playerName) {
    int index = players.indexOf(playerName);
    for (int i = 1; i < players.size(); i++) {
      String candidate = players.get((index + i) % players.size());
      if (!foldedPlayers.contains(candidate)) {
        return candidate;
      }
    }
    throw new IllegalStateException("次に行動できる参加者がいません");
  }

  private static List<String> append(List<String> names, String name) {
    List<String> updated = new ArrayList<>(names);
    updated.add(name);
    return List.copyOf(updated);
  }

  /** 今の段階のベットの受付が終わっていればtrueを返す。 */
  public synchronized boolean isBettingClosed() {
    return bettingClosed;
  }

  /** フォールドした参加者を、フォールドした順に返す。 */
  public synchronized List<String> getFoldedPlayers() {
    return foldedPlayers;
  }

  /**
   * 指定したプレイヤーのコール、チェック、レイズを処理する。
   * この処理ではターン移動とフォールド記録は行わない。
   */
  public synchronized BetResult processBet(String playerName, String action, int raiseAmount) {
    if (!started) {
      return rejectedBet(playerName, action, 0, "対戦が開始されていません");
    }
    if (!players.contains(playerName)) {
      throw new IllegalArgumentException("対戦の参加者ではありません: " + playerName);
    }

    String normalizedAction = action == null ? "" : action.toUpperCase();
    int balance = getChipBalance(playerName);
    int stageBetAmount = stageBetAmounts.getOrDefault(playerName, 0);

    if ("CHECK".equals(normalizedAction)) {
      if (stageBetAmount != highestStageBet) {
        return rejectedBet(playerName, normalizedAction, balance, "チェックできません");
      }
      return new BetResult(playerName, "CHECK", 0, stageBetAmount,
          getTotalBetAmount(playerName), balance, true, null);
    }

    if ("CALL".equals(normalizedAction)) {
      int requiredAmount = highestStageBet - stageBetAmount;
      if (requiredAmount == 0) {
        return new BetResult(playerName, "CHECK", 0, stageBetAmount,
            getTotalBetAmount(playerName), balance, true, null);
      }
      if (requiredAmount > balance) {
        return rejectedBet(playerName, "CALL", balance, "残高が不足しています");
      }
      return applyBet(playerName, "CALL", requiredAmount);
    }

    if ("RAISE".equals(normalizedAction)) {
      if (raiseAmount < 10) {
        return rejectedBet(playerName, "RAISE", balance, "レイズ上乗せは10枚以上必要です");
      }
      int requiredAmount = highestStageBet - stageBetAmount + raiseAmount;
      if (requiredAmount > balance) {
        return rejectedBet(playerName, "RAISE", balance, "残高が不足しています");
      }
      return applyBet(playerName, "RAISE", requiredAmount);
    }

    return rejectedBet(playerName, normalizedAction, balance, "不正なアクションです");
  }

  private BetResult applyBet(String playerName, String action, int paidAmount) {
    int balance = getChipBalance(playerName);
    int remainingBalance = balance - paidAmount;

    List<PlayerChip> updatedChips = new ArrayList<>();
    for (PlayerChip chip : playerChips) {
      if (chip.playerName().equals(playerName)) {
        updatedChips.add(new PlayerChip(playerName, remainingBalance));
      } else {
        updatedChips.add(chip);
      }
    }
    playerChips = List.copyOf(updatedChips);

    int nextStageAmount = stageBetAmounts.getOrDefault(playerName, 0) + paidAmount;
    int nextTotalAmount = totalBetAmounts.getOrDefault(playerName, 0) + paidAmount;

    Map<String, Integer> updatedStageBets = new LinkedHashMap<>(stageBetAmounts);
    updatedStageBets.put(playerName, nextStageAmount);
    stageBetAmounts = Map.copyOf(updatedStageBets);

    Map<String, Integer> updatedTotalBets = new LinkedHashMap<>(totalBetAmounts);
    updatedTotalBets.put(playerName, nextTotalAmount);
    totalBetAmounts = Map.copyOf(updatedTotalBets);

    highestStageBet = Math.max(highestStageBet, nextStageAmount);

    return new BetResult(playerName, action, paidAmount, nextStageAmount,
        nextTotalAmount, remainingBalance, true, null);
  }

  private BetResult rejectedBet(String playerName, String action,
      int balance, String rejectionReason) {
    int stageBetAmount = stageBetAmounts.getOrDefault(playerName, 0);
    int totalBetAmount = totalBetAmounts.getOrDefault(playerName, 0);
    return new BetResult(playerName, action, 0, stageBetAmount,
        totalBetAmount, balance, false, rejectionReason);
  }

  /** 指定したプレイヤーの今の段階でのベット額を返す。 */
  public synchronized int getStageBetAmount(String playerName) {
    if (!players.contains(playerName)) {
      throw new IllegalArgumentException("対戦の参加者ではありません: " + playerName);
    }
    return stageBetAmounts.getOrDefault(playerName, 0);
  }

  /** 指定したプレイヤーの対戦全体でのベット合計額を返す。 */
  public synchronized int getTotalBetAmount(String playerName) {
    if (!players.contains(playerName)) {
      throw new IllegalArgumentException("対戦の参加者ではありません: " + playerName);
    }
    return totalBetAmounts.getOrDefault(playerName, 0);
  }

  /** 今の段階の最高ベット額を返す。 */
  public synchronized int getHighestStageBet() {
    return highestStageBet;
  }

  /** 今の段階の参加者全員のベット合計額を返す。 */
  public synchronized int getStageBetTotal() {
    int total = 0;
    for (Integer amount : stageBetAmounts.values()) {
      total += amount;
    }
    return total;
  }

  /** 現在のストリートを返す。 */
  public synchronized Street getCurrentStreet() {
    return street;
  }
}
