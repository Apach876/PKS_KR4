package com.example.dataCenter.service;

import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.AdminDto.TempPasswordResponse;
import com.example.dataCenter.model.dto.AdminDto.UserRequest;
import com.example.dataCenter.model.dto.AdminDto.UserView;
import com.example.dataCenter.model.dto.PageResponse;
import com.example.dataCenter.model.entity.Role;
import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.repository.UserRepository;
import com.example.dataCenter.util.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserAdminService {

  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final TemporaryPasswordGenerator generator;
  private final RefreshTokenService refreshTokens;
  private final AuditService audit;

  @Transactional(readOnly = true)
  public PageResponse<UserView> list(Pageable pageable) {
    return PageResponse.from(users.findAll(pageable), u -> UserMapper.toView(u, null));
  }

  @Transactional
  public UserView create(UserRequest request) {
    String username = request.username().trim().toLowerCase(Locale.ROOT);
    if (users.existsByUsername(username)) {
      throw ApiException.conflict("Логин «" + username + "» уже занят");
    }
    String temporary = generator.generate();
    User user = new User();
    user.setUsername(username);
    user.setName(request.name().trim());
    user.setRole(request.role());
    user.setActive(request.active() == null || request.active());
    user.setPasswordHash(encoder.encode(temporary));
    user.setMustChangePassword(true);
    User saved = users.saveAndFlush(user);
    audit.record("USER_CREATED", "USER", saved.getId(), "Создан пользователь " + username + " с ролью " + saved.getRole());
    return UserMapper.toView(saved, temporary);
  }

  @Transactional
  public UserView update(UUID id, UserRequest request) {
    User user = users.findById(id).orElseThrow(() -> ApiException.notFound("Пользователь не найден"));
    String username = request.username().trim().toLowerCase(Locale.ROOT);
    boolean active = request.active() == null || request.active();
    User current = CurrentUser.require();
    if (current.getId().equals(id) && (request.role() != Role.ADMIN || !active)) {
      throw ApiException.badRequest("Нельзя отключить себя или снять с себя роль администратора");
    }
    if (!username.equals(user.getUsername()) && users.existsByUsername(username)) {
      throw ApiException.conflict("Логин «" + username + "» уже занят");
    }
    boolean sessionsAffected = user.isActive() != active || user.getRole() != request.role();
    user.setUsername(username);
    user.setName(request.name().trim());
    user.setRole(request.role());
    user.setActive(active);
    User saved = users.saveAndFlush(user);
    if (sessionsAffected) {
      refreshTokens.revokeAll(id);
    }
    audit.record("USER_UPDATED", "USER", id, "Изменён пользователь " + username + ", роль " + saved.getRole() + ", активен: " + active);
    return UserMapper.toView(saved, null);
  }

  @Transactional
  public TempPasswordResponse resetPassword(UUID id) {
    User user = users.findById(id).orElseThrow(() -> ApiException.notFound("Пользователь не найден"));
    String temporary = generator.generate();
    user.setPasswordHash(encoder.encode(temporary));
    user.setMustChangePassword(true);
    user.setFailedAttempts(0);
    user.setLockedUntil(null);
    users.saveAndFlush(user);
    refreshTokens.revokeAll(id);
    audit.record("USER_PASSWORD_RESET", "USER", id, "Сброс пароля пользователя " + user.getUsername());
    return new TempPasswordResponse(temporary);
  }
}
