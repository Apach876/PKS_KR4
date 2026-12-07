package com.example.dataCenter.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDto {

  private AuthDto() {
  }

  public record LoginRequest(
      @NotBlank @Size(max = 64) String username,
      @NotBlank @Size(max = 128) String password,
      @Size(max = 20) String clientType) {
  }

  public record RefreshRequest(@NotBlank @Size(max = 200) String refreshToken) {
  }

  public record ChangePasswordRequest(
      @NotBlank @Size(max = 128) String currentPassword,
      @NotBlank @Size(max = 128) String newPassword) {
  }

  public record TokenResponse(String accessToken, String refreshToken, boolean mustChangePassword) {
  }
}
