package com.example.dataCenter.service;

import com.example.dataCenter.model.dto.AdminDto.UserView;
import com.example.dataCenter.model.entity.User;

public final class UserMapper {

  private UserMapper() {
  }

  public static UserView toView(User user, String temporaryPassword) {
    return new UserView(
        user.getId(),
        user.getName(),
        user.getUsername(),
        user.getRole(),
        user.isActive(),
        user.isMustChangePassword(),
        temporaryPassword);
  }
}
