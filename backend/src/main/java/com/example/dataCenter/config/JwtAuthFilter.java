package com.example.dataCenter.config;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.repository.UserRepository;
import com.example.dataCenter.service.JwtService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtAuthFilter extends OncePerRequestFilter {

  private static final Set<String> ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED = Set.of(
      "/api/auth/me",
      "/api/auth/change-password",
      "/api/auth/logout",
      "/api/auth/refresh");

  private final JwtService jwtService;
  private final UserRepository userRepository;

  public JwtAuthFilter(JwtService jwtService, UserRepository userRepository) {
    this.jwtService = jwtService;
    this.userRepository = userRepository;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith("Bearer ")) {
      User user = resolve(header.substring(7));
      if (user != null) {
        if (user.isMustChangePassword() && !ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED.contains(request.getRequestURI())) {
          JsonErrorWriter.write(request, response, HttpStatus.FORBIDDEN, "Необходимо сменить временный пароль");
          return;
        }
        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
      }
    }
    chain.doFilter(request, response);
  }

  private User resolve(String token) {
    try {
      Claims claims = jwtService.parse(token);
      UUID id = UUID.fromString(claims.getSubject());
      return userRepository.findById(id).filter(User::isEnabled).orElse(null);
    } catch (JwtException | IllegalArgumentException e) {
      return null;
    }
  }
}
