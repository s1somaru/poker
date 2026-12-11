package oit.is.team5.pokergame.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;
import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.service.GameService;

/**
 * 対戦画面（/game）を表示するコントローラ。
 * 表示する値（参加者・チップ・ラウンド・手札）は、すべて GameService から取り出す。
 */
@Controller
public class GameController {

  /** 対戦の状態を持っているクラス。Spring がコンストラクタの引数で渡してくれる */
  private final GameService gameService;

  public GameController(GameService gameService) {
    this.gameService = gameService;
  }

  /**
   * 対戦画面を表示する。
   * 対戦が始まっていなければ、対戦テーブル画面（/tables）へ戻す。
   */
  @GetMapping("/game")
  public String game(HttpSession session, Model model) {
    // 対戦が始まっていなければ、対戦画面は出さずに /tables へ移動させる（AC2）
    if (!gameService.isStarted()) {
      return "redirect:/tables";
    }

    // ログインしたときにセッションへ保存したユーザー名を取り出す（#6 の LoginController が保存している）
    String username = (String) session.getAttribute(LoginController.SESSION_USERNAME);
    RoundState roundState = gameService.getRoundState();

    // 参加者4人の名前とチップ残高（AC1、AC4）
    model.addAttribute("chips", gameService.getPlayerChips());
    // ラウンド番号と、今行動中の参加者（AC3）
    model.addAttribute("roundNumber", roundState.roundNumber());
    model.addAttribute("currentPlayer", roundState.currentPlayer());
    // 自分の手札だけを渡す。ほかの参加者の手札は画面に渡さない（AC5）
    model.addAttribute("myCards", findMyCards(username));
    return "game";
  }

  /**
   * 配られた手札の中から、指定したユーザーの手札（2枚）を探して返す。
   * 参加者でない場合や、ログインしていない場合は、空のリストを返す。
   */
  private List<Card> findMyCards(String username) {
    for (PlayerHand hand : gameService.getPlayerHands()) {
      if (hand.playerName().equals(username)) {
        return hand.cards();
      }
    }
    return List.of();
  }
}
