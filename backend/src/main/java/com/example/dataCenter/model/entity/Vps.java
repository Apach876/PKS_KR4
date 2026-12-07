package com.example.dataCenter.model.entity;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.hibernate.annotations.BatchSize;

import com.example.dataCenter.service.RiskCalculator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "vps")
@Getter
@Setter
@NoArgsConstructor
public class Vps {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "external_id", nullable = false, unique = true, length = 64)
  private String externalId;

  @Column(name = "name", nullable = false, length = 120)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(name = "os", nullable = false, length = 20)
  private OS os;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private Status status;

  @Column(name = "core_count", nullable = false)
  private int coreCount;

  @Column(name = "backup_enabled", nullable = false)
  private boolean backupEnabled;

  @Enumerated(EnumType.STRING)
  @Column(name = "risk", nullable = false, length = 10)
  private Risk risk;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "data_center_id", nullable = false)
  private DataCenter dataCenter;

  @ManyToMany
  @JoinTable(
      name = "vps_tags",
      joinColumns = @JoinColumn(name = "vps_id"),
      inverseJoinColumns = @JoinColumn(name = "tag_id"))
  @BatchSize(size = 50)
  private Set<Tag> tags = new HashSet<>();

  @Column(name = "archived", nullable = false)
  private boolean archived;

  @Version
  @Column(name = "version", nullable = false)
  private Long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @PrePersist
  void onCreate() {
    Instant now = Instant.now();
    createdAt = now;
    updatedAt = now;
    risk = RiskCalculator.calculate(coreCount, backupEnabled);
  }

  @PreUpdate
  void onUpdate() {
    updatedAt = Instant.now();
    risk = RiskCalculator.calculate(coreCount, backupEnabled);
  }

  public void touch() {
    updatedAt = Instant.now();
  }
}
