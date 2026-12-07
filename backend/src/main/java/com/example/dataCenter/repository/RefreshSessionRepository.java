package com.example.dataCenter.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.dataCenter.model.entity.RefreshSession;

public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {

  Optional<RefreshSession> findByTokenHash(String tokenHash);

  @Modifying
  @Query("update RefreshSession s set s.revoked = true where s.user.id = :userId and s.revoked = false")
  int revokeAllByUserId(@Param("userId") UUID userId);
}
