package oit.is.team5.pokergame.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import oit.is.team5.pokergame.model.Card;
import oit.is.team5.pokergame.model.PlayerHand;
import oit.is.team5.pokergame.model.Street;

/** 共通カードの枚数、配列順序、手札との重複を検証する。 */
class CommunityCardsTest {

  @Test
  void 対戦開始時に手札と重ならない共通カード5枚が保持される() {
    GameService service = new GameService(new DeckService(new Random(42)));

    assertTrue(service.start(List.of("a", "b", "c", "d")));

    List<Card> communityCards = service.getCommunityCards();
    List<PlayerHand> hands = service.getPlayerHands();
    HashSet<Card> allDealtCards = new HashSet<>();
    hands.forEach(hand -> allDealtCards.addAll(hand.cards()));

    assertEquals(0, communityCards.size());

    service.setStreet(Street.RIVER);
    List<Card> fiveCommunityCards = service.getCommunityCards();
    assertEquals(5, fiveCommunityCards.size());
    assertTrue(fiveCommunityCards.stream().noneMatch(allDealtCards::contains));
  }

  @Test
  void 段階ごとの公開枚数と配った順序が返される() {
    GameService service = new GameService(new DeckService(new Random(42)));
    service.start(List.of("a", "b", "c", "d"));

    assertEquals(Street.PREFLOP, service.getStreet());
    assertEquals(List.of(), service.getCommunityCards());

    service.setStreet(Street.FLOP);
    List<Card> flop = service.getCommunityCards();
    assertEquals(3, flop.size());

    service.setStreet(Street.TURN);
    List<Card> turn = service.getCommunityCards();
    assertEquals(4, turn.size());
    assertEquals(flop, turn.subList(0, 3));

    service.setStreet(Street.RIVER);
    List<Card> river = service.getCommunityCards();
    assertEquals(5, river.size());
    assertEquals(turn, river.subList(0, 4));
  }
}
