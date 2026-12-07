package com.example.dataCenter.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.dataCenter.exception.ApiException;

public final class PasswordPolicy {

  public static final int MIN_LENGTH = 8;
  public static final int MAX_LENGTH = 64;
  public static final int MAX_BYTES = 72;

  private PasswordPolicy() {
  }

  public static List<String> validate(String password, String username) {
    List<String> problems = new ArrayList<>();
    if (password == null || password.length() < MIN_LENGTH) {
      problems.add("минимум " + MIN_LENGTH + " символов");
      return problems;
    }
    if (password.length() > MAX_LENGTH || password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
      problems.add("слишком длинный пароль");
    }
    if (password.chars().noneMatch(Character::isLetter)) {
      problems.add("нужна хотя бы одна буква");
    }
    if (password.chars().noneMatch(Character::isDigit)) {
      problems.add("нужна хотя бы одна цифра");
    }
    if (password.chars().anyMatch(Character::isWhitespace)) {
      problems.add("пробелы недопустимы");
    }
    if (username != null && username.length() >= 3 && password.toLowerCase(Locale.ROOT).contains(username.toLowerCase(Locale.ROOT))) {
      problems.add("пароль не должен содержать логин");
    }
    return problems;
  }

  public static void check(String password, String username) {
    List<String> problems = validate(password, username);
    if (!problems.isEmpty()) {
      throw ApiException.badRequest("Пароль не соответствует требованиям: " + String.join("; ", problems));
    }
  }

  public static boolean exceedsBcryptLimit(String password) {
    return password != null && password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
  }
}
