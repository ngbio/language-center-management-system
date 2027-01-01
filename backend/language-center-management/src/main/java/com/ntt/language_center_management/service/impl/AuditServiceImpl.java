package com.ntt.language_center_management.service.impl;

import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.repository.BusinessAuditRepository;
import com.ntt.language_center_management.service.AuditService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
  private final BusinessAuditRepository repository;

  @Override
  public void record(User actor, Integer target, Long request, String action, String result, String detail) {
    repository.insert(actor.getId(), actor.getFullName(), target, request, action, result, detail);
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void denied(User actor, Integer target, Long request, String action) {
    record(actor, target, request, action, "DENIED", null);
  }

  @Override
  public List<Map<String, Object>> list(Integer actor, Integer target, Long request, String action,
      String result, Instant from, Instant to, Long before) {
    return repository.list(actor, target, request, action, result, from, to, before);
  }
}
