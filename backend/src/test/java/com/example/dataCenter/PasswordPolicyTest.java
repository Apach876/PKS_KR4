package com.example.dataCenter;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.service.PasswordPolicy;
import com.example.dataCenter.service.TemporaryPasswordGenerator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTest {

  @Test
  void acceptsStrongPassword() {
    assertTrue(PasswordPolicy.validate("Secret2026x", "alice").isEmpty());
  }

  @Test
  void rejectsShortPassword() {
    assertFalse(PasswordPolicy.validate("a1", "alice").isEmpty());
  }

  @Test
  void rejectsPasswordWithoutDigit() {
    assertFalse(PasswordPolicy.validate("onlyletters", "alice").isEmpty());
  }

  @Test
  void rejectsPasswordContainingUsername() {
    List<String> problems = PasswordPolicy.validate("alice12345", "alice");
    assertFalse(problems.isEmpty());
  }

  @Test
  void checkThrowsBadRequest() {
    assertThrows(ApiException.class, () -> PasswordPolicy.check("short", "bob"));
  }

  @Test
  void generatedTemporaryPasswordMatchesPolicy() {
    TemporaryPasswordGenerator generator = new TemporaryPasswordGenerator();
    for (int i = 0; i < 50; i++) {
      assertTrue(PasswordPolicy.validate(generator.generate(), "user").isEmpty());
    }
  }
}
