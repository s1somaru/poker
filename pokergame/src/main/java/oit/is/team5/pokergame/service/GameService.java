package oit.is.team5.pokergame.service;

import java.util.List;

import org.springframework.stereotype.Service;

/**
 * 対戦の開始状態とラウンド情報を保持する。
 */
@Service
public class GameService {

  private static final int FIRST_ROUND_NUMBER = 1;

  private boolean started = false;

  private int roundNumber = 0;

  private List<String> players = List.of();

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

    players = List.copyOf(participants);
    roundNumber = FIRST_ROUND_NUMBER;
    started = true;
    return true;
  }

  public synchronized boolean isStarted() {
    return started;
  }

  public synchronized int getRoundNumber() {
    return roundNumber;
  }

  public synchronized List<String> getPlayers() {
    return players;
  }
}
