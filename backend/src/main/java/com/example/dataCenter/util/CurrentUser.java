package com.example.dataCenter.util;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.dataCenter.model.entity.User;

public final class CurrentUser {

  private CurrentUser() {
  }

  public static Optional<User> get() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.getPrincipal() instanceof User user) {
      return Optional.of(user);
    }
    return Optional.empty();
  }

  public static User require() {
    return get().orElseThrow(() -> com.example.dataCenter.exception.ApiException.unauthorized("Требуется авторизация"));
  }
}
