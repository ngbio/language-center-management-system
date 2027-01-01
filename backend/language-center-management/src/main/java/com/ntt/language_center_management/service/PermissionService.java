package com.ntt.language_center_management.service;

import com.ntt.language_center_management.dto.response.PermissionSnapshot;
import com.ntt.language_center_management.entity.User;
import java.util.Set;

public interface PermissionService {
  static String role(User user) {
    return user.getRoleId().getRoleCode();
  }

  User actor();

  User admin(Integer target);

  void deniedRoute(String method, String path);

  PermissionSnapshot snapshot(User user);

  boolean allowed(User user, String code);

  Set<Integer> blockedConsultants();

  void require(User user, String code, Long requestId);

  PermissionSnapshot read(int id);

  PermissionSnapshot update(int id, long version, Set<String> selected, String reason);
}
