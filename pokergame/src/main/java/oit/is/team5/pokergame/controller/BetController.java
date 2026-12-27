package oit.is.team5.pokergame.controller;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import oit.is.team5.pokergame.model.BetResult;
import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.service.GameService;

/** ベット選択画面、入力内容の確認、ベットの実行、ベットの状況の表示を扱う。 */
@Controller
public class BetController {

  /** 残高が足りないときに GameService が返す拒否の理由。画面用の文に置き換えるために使う */
  private static final String INSUFFICIENT_BALANCE = "残高が不足しています";

  private final GameService gameService;

  public BetController(GameService gameService) {
    this.gameService = gameService;
  }

  @GetMapping("/bet")
  public String bet(HttpSession session, Model model) {
    if (!gameService.isStarted()) {
      return "redirect:/tables";
    }

    return showBet(session, model, "CALL", "");
  }

  @PostMapping("/bet/confirm")
  public String confirm(HttpSession session,
      @RequestParam("action") String action,
      @RequestParam(name = "betAmount", defaultValue = "") String betAmount,
      Model model) {
    if (!gameService.isStarted()) {
      return "redirect:/tables";
    }

    model.addAttribute("confirmed", true);
    return showBet(session, model, action, betAmount);
  }

  /**
   * 選んだ行動（コール、レイズ、フォールド）を実行する（#42）。
   * 成功したら対戦画面へ移動し、拒否されたら理由と一緒にベット画面をもう一度表示する。
   *
   * @param betAmount レイズの上乗せ額。レイズ以外では使わない
   */
  @PostMapping("/bet/place")
  public String place(HttpSession session,
      @RequestParam("action") String action,
      @RequestParam(name = "betAmount", defaultValue = "") String betAmount,
      Model model) {
    if (!gameService.isStarted()) {
      return "redirect:/tables";
    }

    // 参加者以外とログインしていない人は、ベットを実行せずに画面だけ表示する。
    // 自分のターンではないので、画面には「あなたのターンではありません」と表示される。
    String username = (String) session.getAttribute(LoginController.SESSION_USERNAME);
    if (username == null || !gameService.getPlayers().contains(username)) {
      return showBet(session, model, action, betAmount);
    }

    int raiseAmount = 0;
    if ("RAISE".equals(action)) {
      try {
        raiseAmount = parseRaiseAmount(betAmount, gameService.getChipBalance(username));
      } catch (NumberFormatException e) {
        model.addAttribute("errorMessage", "上乗せ額を整数で入力してください");
        return showBet(session, model, action, betAmount);
      }
    }

    // 順番の確認、ベット、ターンの移動は、takeAction() が1回の呼び出しで行う（#41）。
    BetResult result = gameService.takeAction(username, action, raiseAmount);
    if (!result.accepted()) {
      model.addAttribute("errorMessage", INSUFFICIENT_BALANCE.equals(result.rejectionReason())
          ? "チップが足りません。フォールドしてください"
          : result.rejectionReason());
      return showBet(session, model, action, betAmount);
    }
    // 画面を再読み込みしても同じベットが送信されないよう、リダイレクトで対戦画面へ移動する。
    return "redirect:/game";
  }

  /**
   * 入力された上乗せ額を整数にする。
   * 残高より大きい額は、どれも「残高不足」になるので「残高＋1」にそろえる。
   * こうすると、極端に大きい数字を入力されても GameService の計算があふれない。
   *
   * @throws NumberFormatException 空欄や、整数ではない文字の場合
   */
  private int parseRaiseAmount(String betAmount, int balance) {
    return new BigInteger(betAmount.strip())
        .max(BigInteger.ZERO)
        .min(BigInteger.valueOf(balance + 1L))
        .intValueExact();
  }

  /** ベット画面に必要な値をそろえて表示する。action と betAmount は、入力欄に残す値。 */
  private String showBet(HttpSession session, Model model, String action, String betAmount) {
    String username = (String) session.getAttribute(LoginController.SESSION_USERNAME);
    RoundState roundState = gameService.getRoundState();
    boolean myTurn = username != null && username.equals(roundState.currentPlayer());
    model.addAttribute("myTurn", myTurn);
    if (myTurn) {
      // コールに必要な額は、最高額と、自分が今の段階で出した額の差。0ならチェックできる。
      model.addAttribute("callAmount",
          gameService.getHighestStageBet() - gameService.getStageBetAmount(username));
    }
    addBetStatus(model);
    model.addAttribute("action", action);
    model.addAttribute("betAmount", betAmount);
    return "bet";
  }

  /** 参加者ごとのベット額と、今の段階の最高額・合計額を画面に渡す。 */
  private void addBetStatus(Model model) {
    List<String> players = gameService.getPlayers();
    Map<String, Integer> stageBets = new LinkedHashMap<>();
    Map<String, Integer> totalBets = new LinkedHashMap<>();
    for (String player : players) {
      stageBets.put(player, gameService.getStageBetAmount(player));
      totalBets.put(player, gameService.getTotalBetAmount(player));
    }
    model.addAttribute("players", players);
    model.addAttribute("stageBets", stageBets);
    model.addAttribute("totalBets", totalBets);
    model.addAttribute("highestStageBet", gameService.getHighestStageBet());
    model.addAttribute("stageBetTotal", gameService.getStageBetTotal());
  }
}
