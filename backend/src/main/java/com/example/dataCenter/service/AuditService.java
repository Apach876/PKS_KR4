package com.example.dataCenter.service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.config.CorrelationIdFilter;
import com.example.dataCenter.model.entity.AuditEvent;
import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.repository.AuditRepository;
import com.example.dataCenter.util.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuditService {

  private final AuditRepository repository;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void record(String eventType, String entityType, Object entityId, String description) {
    Optional<User> user = CurrentUser.get();
    save(
        user.map(User::getId).orElse(null),
        user.map(User::getUsername).orElse("system"),
        eventType,
        entityType,
        entityId,
        description);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void recordAs(UUID userId, String username, String eventType, String entityType, Object entityId, String description) {
    save(userId, username, eventType, entityType, entityId, description);
  }

  private void save(UUID userId, String username, String eventType, String entityType, Object entityId, String description) {
    AuditEvent event = new AuditEvent();
    event.setUserId(userId);
    event.setUsername(cut(username == null ? "unknown" : username, 64));
    event.setEventType(cut(eventType, 40));
    event.setEntityType(cut(entityType, 40));
    event.setEntityId(entityId == null ? null : cut(entityId.toString(), 64));
    event.setDescription(cut(description, 500));
    event.setCorrelationId(cut(MDC.get(CorrelationIdFilter.MDC_KEY), 64));
    event.setCreatedAt(Instant.now());
    repository.save(event);
  }

  private static String cut(String value, int max) {
    if (value == null) {
      return null;
    }
    return value.length() <= max ? value : value.substring(0, max);
  }
}
