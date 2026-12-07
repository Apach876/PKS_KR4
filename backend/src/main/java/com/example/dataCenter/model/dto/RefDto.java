package com.example.dataCenter.model.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class RefDto {

  private RefDto() {
  }

  public record DataCenterView(UUID id, String name, String location, boolean active) {
  }

  public record DataCenterRequest(
      @NotBlank @Size(max = 120) String name,
      @NotBlank @Size(max = 200) String location,
      Boolean active) {
  }
}
