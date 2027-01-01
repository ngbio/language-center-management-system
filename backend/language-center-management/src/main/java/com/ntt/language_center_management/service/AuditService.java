package com.ntt.language_center_management.service;

import com.ntt.language_center_management.entity.User;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface AuditService {
  void record(User actor, Integer target, Long request, String action, String result, String detail);

  void denied(User actor, Integer target, Long request, String action);

  List<Map<String, Object>> list(Integer actor, Integer target, Long request, String action,
      String result, Instant from, Instant to, Long before);
}
