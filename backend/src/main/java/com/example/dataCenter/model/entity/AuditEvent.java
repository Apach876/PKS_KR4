package com.example.dataCenter.model.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "user_id")
  private UUID userId;

  @Column(name = "username", nullable = false, length = 64)
  private String username;

  @Column(name = "event_type", nullable = false, length = 40)
  private String eventType;

  @Column(name = "entity_type", length = 40)
  private String entityType;

  @Column(name = "entity_id", length = 64)
  private String entityId;

  @Column(name = "description", length = 500)
  private String description;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
