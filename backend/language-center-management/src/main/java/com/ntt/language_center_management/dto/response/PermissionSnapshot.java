package com.ntt.language_center_management.dto.response;

import com.ntt.language_center_management.access.PermissionCatalog;
import java.util.List;
import java.util.Set;

public record PermissionSnapshot(int userId, String role, List<PermissionCatalog.Item> catalog,
      Set<String> permissions, long version) {}
