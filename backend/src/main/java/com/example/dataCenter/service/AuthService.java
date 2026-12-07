package com.example.dataCenter.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.AdminDto.UserView;
import com.example.dataCenter.model.dto.AuthDto.ChangePasswordRequest;
import com.example.dataCenter.model.dto.AuthDto.LoginRequest;
import com.example.dataCenter.model.dto.AuthDto.TokenResponse;
import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.repository.UserRepository;
import com.example.dataCenter.util.CurrentUser;

@Service
public class AuthService {

  private static final String INVALID_CREDENTIALS = "Неверный логин или пароль";
  private static final String LOCKED = "Слишком много неудачных попыток входа. Повторите позже";

  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final JwtService jwtService;
  private final RefreshTokenService refreshTokens;
  private final AuditService audit;
  private final int maxAttempts;
  private final long lockMinutes;

  public AuthService(
      UserRepository users,
      PasswordEncoder encoder,
      JwtService jwtService,
      RefreshTokenService refreshTokens,
      AuditService audit,
      @Value("${app.security.max-failed-attempts}") int maxAttempts,
      @Value("${app.security.lock-minutes}") long lockMinutes) {
    this.users = users;
    this.encoder = encoder;
    this.jwtService = jwtService;
    this.refreshTokens = refreshTokens;
    this.audit = audit;
    this.maxAttempts = maxAttempts;
    this.lockMinutes = lockMinutes;
  }

  @Transactional(noRollbackFor = ApiException.class)
  public TokenResponse login(LoginRequest request, String userAgent) {
    String username = request.username().trim().toLowerCase(Locale.ROOT);
    User user = users.findByUsername(username).orElse(null);

    if (user == null || PasswordPolicy.exceedsBcryptLimit(request.password())) {
      audit.recordAs(null, username, "LOGIN_FAILED", "USER", null, "Неверный логин или пароль");
      throw ApiException.unauthorized(INVALID_CREDENTIALS);
    }

    Instant now = Instant.now();
    if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
      audit.recordAs(user.getId(), username, "LOGIN_BLOCKED", "USER", user.getId(), "Вход заблокирован после неудачных попыток");
      throw ApiException.tooMany(LOCKED);
    }

    if (!encoder.matches(request.password(), user.getPasswordHash())) {
      int attempts = user.getFailedAttempts() + 1;
      if (attempts >= maxAttempts) {
        user.setLockedUntil(now.plus(lockMinutes, ChronoUnit.MINUTES));
        user.setFailedAttempts(0);
        users.save(user);
        audit.recordAs(user.getId(), username, "LOGIN_BLOCKED", "USER", user.getId(), "Учётная запись временно заблокирована");
        throw ApiException.tooMany(LOCKED);
      }
      user.setFailedAttempts(attempts);
      users.save(user);
      audit.recordAs(user.getId(), username, "LOGIN_FAILED", "USER", user.getId(), "Неверный пароль, попытка " + attempts);
      throw ApiException.unauthorized(INVALID_CREDENTIALS);
    }

    if (!user.isActive()) {
      audit.recordAs(user.getId(), username, "LOGIN_DENIED", "USER", user.getId(), "Учётная запись отключена");
      throw ApiException.forbidden("Учётная запись отключена");
    }

    user.setFailedAttempts(0);
    user.setLockedUntil(null);
    users.save(user);
    audit.recordAs(user.getId(), username, "LOGIN_SUCCESS", "USER", user.getId(), "Успешный вход");
    return tokens(user, userAgent);
  }

  @Transactional(noRollbackFor = ApiException.class)
  public TokenResponse refresh(String refreshToken, String userAgent) {
    User user = refreshTokens.consume(refreshToken);
    if (!user.isActive()) {
      throw ApiException.unauthorized("Учётная запись отключена");
    }
    return tokens(user, userAgent);
  }

  @Transactional
  public void logout(String refreshToken) {
    refreshTokens.revoke(refreshToken);
    audit.record("LOGOUT", "USER", CurrentUser.get().map(User::getId).orElse(null), "Выход из системы");
  }

  @Transactional(readOnly = true)
  public UserView me() {
    User user = users.findById(CurrentUser.require().getId())
        .orElseThrow(() -> ApiException.unauthorized("Пользователь не найден"));
    return UserMapper.toView(user, null);
  }

  @Transactional
  public TokenResponse changePassword(ChangePasswordRequest request, String userAgent) {
    User user = users.findById(CurrentUser.require().getId())
        .orElseThrow(() -> ApiException.unauthorized("Пользователь не найден"));
    if (PasswordPolicy.exceedsBcryptLimit(request.currentPassword())
        || !encoder.matches(request.currentPassword(), user.getPasswordHash())) {
      throw ApiException.badRequest("Текущий пароль указан неверно");
    }
    if (request.currentPassword().equals(request.newPassword())) {
      throw ApiException.badRequest("Новый пароль должен отличаться от текущего");
    }
    PasswordPolicy.check(request.newPassword(), user.getUsername());
    user.setPasswordHash(encoder.encode(request.newPassword()));
    user.setMustChangePassword(false);
    users.save(user);
    refreshTokens.revokeAll(user.getId());
    audit.record("PASSWORD_CHANGED", "USER", user.getId(), "Пользователь сменил пароль");
    return tokens(user, userAgent);
  }

  private TokenResponse tokens(User user, String userAgent) {
    return new TokenResponse(
        jwtService.generateAccessToken(user),
        refreshTokens.issue(user, userAgent),
        user.isMustChangePassword());
  }
}
