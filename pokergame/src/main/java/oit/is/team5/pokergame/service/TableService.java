package oit.is.team5.pokergame.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class TableService {

  public static final int SEAT_COUNT = 4;

  private final List<String> participants = new ArrayList<>();

  public synchronized JoinResult join(String username) {
    if (username == null || username.isBlank()) {
      return JoinResult.INVALID;
    }
    if (participants.contains(username)) {
      return JoinResult.DUPLICATE;
    }
    if (participants.size() >= SEAT_COUNT) {
      return JoinResult.FULL;
    }

    participants.add(username);
    return JoinResult.SUCCESS;
  }

  public synchronized List<String> getParticipants() {
    return Collections.unmodifiableList(new ArrayList<>(participants));
  }

  public synchronized boolean isReady() {
    return participants.size() == SEAT_COUNT;
  }

  public synchronized void clear() {
    participants.clear();
  }

  public enum JoinResult {
    SUCCESS,
    DUPLICATE,
    FULL,
    INVALID
  }
}
