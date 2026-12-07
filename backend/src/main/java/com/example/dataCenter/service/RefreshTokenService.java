package com.example.dataCenter.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.entity.RefreshSession;
import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.repository.RefreshSessionRepository;
import com.example.dataCenter.util.Hashing;

@Service
public class RefreshTokenService {

  private final RefreshSessionRepository repository;
  private final long ttlDays;
  private final SecureRandom random = new SecureRandom();

  public RefreshTokenService(
      RefreshSessionRepository repository,
      @Value("${app.jwt.refresh-ttl-days}") long ttlDays) {
    this.repository = repository;
    this.ttlDays = ttlDays;
  }

  @Transactional
  public String issue(User user, String userAgent) {
    byte[] bytes = new byte[48];
    random.nextBytes(bytes);
    String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    Instant now = Instant.now();
    RefreshSession session = new RefreshSession();
    session.setUser(user);
    session.setTokenHash(Hashing.sha256Hex(raw));
    session.setCreatedAt(now);
    session.setExpiresAt(now.plus(ttlDays, ChronoUnit.DAYS));
    session.setUserAgent(userAgent == null ? null : userAgent.substring(0, Math.min(userAgent.length(), 255)));
    repository.save(session);
    return raw;
  }

  @Transactional(noRollbackFor = ApiException.class)
  public User consume(String raw) {
    RefreshSession session = repository.findByTokenHash(Hashing.sha256Hex(raw))
        .orElseThrow(() -> ApiException.unauthorized("Сессия недействительна"));
    if (session.isRevoked()) {
      repository.revokeAllByUserId(session.getUser().getId());
      throw ApiException.unauthorized("Сессия отозвана");
    }
    if (session.getExpiresAt().isBefore(Instant.now())) {
      throw ApiException.unauthorized("Сессия истекла");
    }
    session.setRevoked(true);
    return session.getUser();
  }

  @Transactional
  public void revoke(String raw) {
    repository.findByTokenHash(Hashing.sha256Hex(raw)).ifPresent(s -> s.setRevoked(true));
  }

  @Transactional
  public void revokeAll(UUID userId) {
    repository.revokeAllByUserId(userId);
  }
}
