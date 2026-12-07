package com.example.dataCenter.model.dto;

import java.time.Instant;
import java.util.List;

public record ApiError(
    Instant timestamp,
    int status,
    String error,
    String message,
    String path,
    String correlationId,
    List<FieldProblem> errors) {

  public record FieldProblem(String field, String message) {
  }
}
