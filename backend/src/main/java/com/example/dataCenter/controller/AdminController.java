package com.example.dataCenter.controller;

import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.dataCenter.model.dto.AdminDto.AuditView;
import com.example.dataCenter.model.dto.AdminDto.TempPasswordResponse;
import com.example.dataCenter.model.dto.AdminDto.UserRequest;
import com.example.dataCenter.model.dto.AdminDto.UserView;
import com.example.dataCenter.model.dto.PageResponse;
import com.example.dataCenter.service.AuditQueryService;
import com.example.dataCenter.service.UserAdminService;
import com.example.dataCenter.util.PageParams;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

  private static final Set<String> USER_SORT = Set.of("username", "name", "role", "active", "createdAt");
  private static final Set<String> AUDIT_SORT = Set.of("createdAt", "username", "eventType", "entityType");

  private final UserAdminService userService;
  private final AuditQueryService auditService;

  @GetMapping("/users")
  public PageResponse<UserView> users(
      @RequestParam(required = false) String sort,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return userService.list(PageParams.of(sort, page, size, USER_SORT, "createdAt", Sort.Direction.ASC));
  }

  @PostMapping("/users")
  @ResponseStatus(HttpStatus.CREATED)
  public UserView createUser(@Valid @RequestBody UserRequest request) {
    return userService.create(request);
  }

  @PutMapping("/users/{id}")
  public UserView updateUser(@PathVariable UUID id, @Valid @RequestBody UserRequest request) {
    return userService.update(id, request);
  }

  @PostMapping("/users/{id}/reset-password")
  public TempPasswordResponse resetPassword(@PathVariable UUID id) {
    return userService.resetPassword(id);
  }

  @GetMapping("/audit")
  public PageResponse<AuditView> audit(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String sort,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return auditService.search(q, PageParams.of(sort, page, size, AUDIT_SORT, "createdAt", Sort.Direction.DESC));
  }
}
