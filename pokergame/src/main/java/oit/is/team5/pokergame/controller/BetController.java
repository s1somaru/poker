package oit.is.team5.pokergame.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import oit.is.team5.pokergame.model.RoundState;
import oit.is.team5.pokergame.service.GameService;

/** ベット選択画面、入力内容の確認、ベットの状況の表示を扱う。 */
@Controller
public class BetController {

  private final GameService gameService;

  public BetController(GameService gameService) {
    this.gameService = gameService;
  }

  @GetMapping("/bet")
  public String bet(HttpSession session, Model model) {
    if (!gameService.isStarted()) {
      return "redirect:/tables";
    }

    String username = (String) session.getAttribute(LoginController.SESSION_USERNAME);
    RoundState roundState = gameService.getRoundState();
    model.addAttribute("myTurn", username != null && username.equals(roundState.currentPlayer()));
    addBetStatus(model);
    model.addAttribute("action", "CALL");
    model.addAttribute("betAmount", "");
    return "bet";
  }

  @PostMapping("/bet/confirm")
  public String confirm(HttpSession session,
      @RequestParam("action") String action,
      @RequestParam("betAmount") String betAmount,
      Model model) {
    if (!gameService.isStarted()) {
      return "redirect:/tables";
    }

    String username = (String) session.getAttribute(LoginController.SESSION_USERNAME);
    RoundState roundState = gameService.getRoundState();
    model.addAttribute("myTurn", username != null && username.equals(roundState.currentPlayer()));
    addBetStatus(model);
    model.addAttribute("action", action);
    model.addAttribute("betAmount", betAmount);
    model.addAttribute("confirmed", true);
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
