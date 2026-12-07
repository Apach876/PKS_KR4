package com.example.dataCenter.config;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.model.entity.Role;
import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.repository.UserRepository;
import com.example.dataCenter.service.PasswordPolicy;

@Component
@ConditionalOnProperty(name = "app.bootstrap.enabled", havingValue = "true", matchIfMissing = true)
public class BootstrapRunner implements ApplicationRunner {

  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final String adminUsername;
  private final String adminPassword;

  public BootstrapRunner(
      UserRepository users,
      PasswordEncoder encoder,
      @Value("${app.bootstrap.admin-username}") String adminUsername,
      @Value("${app.bootstrap.admin-password}") String adminPassword) {
    this.users = users;
    this.encoder = encoder;
    this.adminUsername = adminUsername;
    this.adminPassword = adminPassword;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (users.count() > 0) {
      return;
    }
    String username = adminUsername.trim().toLowerCase(Locale.ROOT);
    PasswordPolicy.check(adminPassword, username);
    User admin = new User();
    admin.setUsername(username);
    admin.setName("Администратор");
    admin.setRole(Role.ADMIN);
    admin.setActive(true);
    admin.setMustChangePassword(true);
    admin.setPasswordHash(encoder.encode(adminPassword));
    users.save(admin);
  }
}
