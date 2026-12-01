package oit.is.team5.pokergame.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.servlet.http.HttpSession;
import oit.is.team5.pokergame.service.TableService;

/**
 * 固定4人対戦テーブルの準備状況と参加処理を扱う。
 */
@Controller
public class TableController {

  static final int SEAT_COUNT = TableService.SEAT_COUNT;

  private final TableService tableService;

  public TableController(TableService tableService) {
    this.tableService = tableService;
  }

  @GetMapping("/tables")
  public String lobby(Model model) {
    List<String> participants = tableService.getParticipants();

    List<String> seats = new ArrayList<>();
    for (int i = 0; i < SEAT_COUNT; i++) {
      seats.add(i < participants.size() ? participants.get(i) : null);
    }

    model.addAttribute("seats", seats);
    model.addAttribute("participantCount", participants.size());
    model.addAttribute("seatCount", SEAT_COUNT);
    model.addAttribute("waiting", participants.size() < SEAT_COUNT);
    model.addAttribute("ready", tableService.isReady());
    return "table-lobby";
  }

  @PostMapping("/tables/join")
  public String join(HttpSession session, Model model) {
    String username = (String) session.getAttribute(LoginController.SESSION_USERNAME);

    TableService.JoinResult result = tableService.join(username);
    if (result == TableService.JoinResult.DUPLICATE) {
      model.addAttribute("error", "すでにこの席へ参加しています");
      populateLobbyModel(model);
      return "table-lobby";
    }
    if (result == TableService.JoinResult.FULL) {
      model.addAttribute("error", "席が満員です");
      populateLobbyModel(model);
      return "table-lobby";
    }

    return "redirect:/tables";
  }

  @PostMapping("/tables/start")
  public String start(Model model) {
    if (!tableService.isReady()) {
      model.addAttribute("error", "4人揃っていないため対戦を開始できません");
      populateLobbyModel(model);
      return "table-lobby";
    }

    // 実際の対戦開始処理は、依存するround-start Issueで実装する。
    return "redirect:/tables";
  }

  private void populateLobbyModel(Model model) {
    List<String> participants = tableService.getParticipants();
    List<String> seats = new ArrayList<>();
    for (int i = 0; i < SEAT_COUNT; i++) {
      seats.add(i < participants.size() ? participants.get(i) : null);
    }
    model.addAttribute("seats", seats);
    model.addAttribute("participantCount", participants.size());
    model.addAttribute("seatCount", SEAT_COUNT);
    model.addAttribute("waiting", participants.size() < SEAT_COUNT);
    model.addAttribute("ready", tableService.isReady());
  }

}
