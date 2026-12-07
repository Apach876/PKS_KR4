package com.example.dataCenter.model.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.example.dataCenter.model.entity.OS;
import com.example.dataCenter.model.entity.Risk;
import com.example.dataCenter.model.entity.Status;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class VpsDto {

  private VpsDto() {
  }

  public record DcRef(UUID id, String name) {
  }

  public record VpsView(
      UUID id,
      String externalId,
      String name,
      OS os,
      Status status,
      int coreCount,
      boolean backupEnabled,
      Risk risk,
      DcRef dataCenter,
      List<String> tags,
      Instant createdAt,
      Instant updatedAt,
      Long version,
      boolean archived) {
  }

  public record VpsRequest(
      @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "допустимы буквы, цифры, точка, дефис и подчёркивание") String externalId,
      @NotBlank @Size(max = 120) String name,
      @NotNull OS os,
      @NotNull Status status,
      @NotNull @Min(1) @Max(256) Integer coreCount,
      @NotNull Boolean backupEnabled,
      @NotNull UUID dataCenterId,
      @Size(max = 20) List<@NotBlank @Size(max = 40) String> tags,
      Long version) {
  }

  public record NoteView(UUID id, String text, boolean pinned, String author, Instant createdAt, Instant updatedAt) {
  }

  public record NoteRequest(@NotBlank @Size(max = 2000) String text, boolean pinned) {
  }

  public enum BulkAction {
    ARCHIVE, RESTORE, SET_STATUS, ADD_TAG, REMOVE_TAG
  }

  public record BulkRequest(
      @NotEmpty @Size(max = 500) List<@NotNull UUID> ids,
      @NotNull BulkAction action,
      @Size(max = 40) String value) {
  }

  public record BulkFailure(UUID id, String message) {
  }

  public record BulkResult(List<UUID> succeeded, List<BulkFailure> failed) {
  }

  public enum ImportMode {
    NEW_ONLY, UPDATE_BY_EXTERNAL_ID
  }

  public record RowError(int row, String message) {
  }

  public record ImportPreview(UUID importId, int validRows, int invalidRows, List<RowError> errors) {
  }

  public record ImportApplyRequest(@NotNull UUID importId, @NotNull ImportMode mode) {
  }

  public record ImportResult(int created, int updated, int skipped) {
  }
}
