package com.ntt.language_center_management.repository.projection;

public record StoredPermissions(int userId, String role, String denied, long revision) {}
