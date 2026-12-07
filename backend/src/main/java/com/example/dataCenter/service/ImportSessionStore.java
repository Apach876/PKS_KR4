package com.example.dataCenter.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.example.dataCenter.model.dto.VpsDto.ImportMode;

@Component
public class ImportSessionStore {

  private static final Duration TTL = Duration.ofMinutes(30);

  public record Session(UUID id, UUID userId, ImportMode mode, List<ImportRow> rows, Instant createdAt) {
  }

  private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

  public UUID put(UUID userId, ImportMode mode, List<ImportRow> rows) {
    Instant now = Instant.now();
    sessions.values().removeIf(s -> s.createdAt().plus(TTL).isBefore(now));
    UUID id = UUID.randomUUID();
    sessions.put(id, new Session(id, userId, mode, List.copyOf(rows), now));
    return id;
  }

  public Optional<Session> get(UUID id, UUID userId) {
    Session session = sessions.get(id);
    if (session == null || !session.userId().equals(userId) || session.createdAt().plus(TTL).isBefore(Instant.now())) {
      return Optional.empty();
    }
    return Optional.of(session);
  }

  public void remove(UUID id) {
    sessions.remove(id);
  }
}
