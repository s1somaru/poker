package oit.is.team5.pokergame.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.PlayerChip;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.RoundState;

/**
 * 対戦の開始状態とラウンド情報を保持する。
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

  private final DeckService deckService;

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

    // 参加者の順に、全員へ同じ枚数の初期チップを渡す。
    List<PlayerChip> initialChips = new ArrayList<>();
    for (String participant : participants) {
      initialChips.add(new PlayerChip(participant, INITIAL_CHIPS));
    }

    players = List.copyOf(participants);
    playerHands = List.copyOf(dealtHands);
    playerChips = List.copyOf(initialChips);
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

  /**
   * 各プレイヤーのチップ残高を、参加者の順に返す。対戦開始前は空の一覧を返す。
   *
   * @return 外から書き換えられないチップ残高の一覧
   */
  public synchronized List<PlayerChip> getPlayerChips() {
    return playerChips;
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
}
