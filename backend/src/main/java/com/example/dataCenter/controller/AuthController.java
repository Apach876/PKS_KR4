package com.example.dataCenter.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dataCenter.model.dto.AdminDto.UserView;
import com.example.dataCenter.model.dto.AuthDto.ChangePasswordRequest;
import com.example.dataCenter.model.dto.AuthDto.LoginRequest;
import com.example.dataCenter.model.dto.AuthDto.RefreshRequest;
import com.example.dataCenter.model.dto.AuthDto.TokenResponse;
import com.example.dataCenter.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @PostMapping("/login")
  public TokenResponse login(
      @Valid @RequestBody LoginRequest request,
      @RequestHeader(value = "User-Agent", required = false) String userAgent) {
    return authService.login(request, userAgent);
  }

  @PostMapping("/refresh")
  public TokenResponse refresh(
      @Valid @RequestBody RefreshRequest request,
      @RequestHeader(value = "User-Agent", required = false) String userAgent) {
    return authService.refresh(request.refreshToken(), userAgent);
  }

  @PostMapping("/logout")
  public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
    authService.logout(request.refreshToken());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/me")
  public UserView me() {
    return authService.me();
  }

  @PostMapping("/change-password")
  public TokenResponse changePassword(
      @Valid @RequestBody ChangePasswordRequest request,
      @RequestHeader(value = "User-Agent", required = false) String userAgent) {
    return authService.changePassword(request, userAgent);
  }
}
