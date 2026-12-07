package com.example.dataCenter.model.dto;

import java.time.Instant;
import java.util.UUID;

import com.example.dataCenter.model.entity.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AdminDto {

  private AdminDto() {
  }

  public record UserView(
      UUID id,
      String name,
      String username,
      Role role,
      boolean active,
      boolean mustChangePassword,
      String temporaryPassword) {
  }

  public record UserRequest(
      @NotBlank @Size(max = 120) String name,
      @NotBlank @Size(min = 3, max = 64) @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "допустимы буквы, цифры, точка, дефис и подчёркивание") String username,
      @NotNull Role role,
      Boolean active) {
  }

  public record TempPasswordResponse(String temporaryPassword) {
  }

  public record AuditView(
      UUID id,
      String username,
      String eventType,
      String entityType,
      String entityId,
      String description,
      String correlationId,
      Instant createdAt) {
  }
}
