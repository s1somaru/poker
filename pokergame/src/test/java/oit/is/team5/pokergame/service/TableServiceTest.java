package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TableServiceTest {

  @Test
  void 初回参加すると参加者一覧へ利用者が追加される() {
    TableService service = new TableService();

    TableService.JoinResult result = service.join("akari");

    assertEquals(TableService.JoinResult.SUCCESS, result);
    assertEquals(java.util.List.of("akari"), service.getParticipants());
  }

  @Test
  void 同じ利用者が重複参加すると失敗する() {
    TableService service = new TableService();
    service.join("akari");

    TableService.JoinResult result = service.join("akari");

    assertEquals(TableService.JoinResult.DUPLICATE, result);
    assertEquals(java.util.List.of("akari"), service.getParticipants());
  }

  @Test
  void 定員4人まで参加でき5人目は満員で失敗する() {
    TableService service = new TableService();
    service.join("a");
    service.join("b");
    service.join("c");
    service.join("d");

    TableService.JoinResult result = service.join("e");

    assertEquals(TableService.JoinResult.FULL, result);
    assertEquals(4, service.getParticipants().size());
  }
}
