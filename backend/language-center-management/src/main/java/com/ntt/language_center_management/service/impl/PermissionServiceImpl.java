package com.ntt.language_center_management.service.impl;

import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;
import com.ntt.language_center_management.access.PermissionCatalog;
import com.ntt.language_center_management.dto.response.PermissionSnapshot;
import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.exception.*;
import com.ntt.language_center_management.repository.AccountPermissionRepository;
import com.ntt.language_center_management.repository.UserRepository;
import com.ntt.language_center_management.service.AuditService;
import com.ntt.language_center_management.service.PermissionService;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.ntt.language_center_management.service.PermissionService.role;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {
  private final UserRepository users;
  private final AccountPermissionRepository permissions;
  private final AuditService audit;
  private final Optional<FirebaseApp> firebase;

  @Override
  public User actor() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null) throw new UnauthorizedException("Cần đăng nhập");
    return users.findByEmailIgnoreCase(auth.getName())
        .orElseThrow(() -> new UnauthorizedException("Tài khoản không tồn tại"));
  }

  @Override
  public User admin(Integer target) {
    User actor = actor();
    if (!"ADMIN".equals(role(actor))) {
      audit.denied(actor, target, null, "MANAGE_PERMISSIONS");
      throw new ForbiddenException("Chỉ quản trị viên được quản lý quyền");
    }
    return actor;
  }

  @Override
  public void deniedRoute(String method, String path) {
    // Spring Security rejects wrong roles before MVC handlers are reached.
    String action = path.contains("/permissions") ? "MANAGE_PERMISSIONS"
        : path.contains("/requests") ? "REQUEST_ACCESS" : "API_ACCESS";
    audit.denied(actor(), null, null, action + "_" + method);
  }

  @Override
  public PermissionSnapshot snapshot(User user) {
    String role = role(user);
    if ("ADMIN".equals(role)) return new PermissionSnapshot(user.getId(), role, List.of(), Set.of(), 0);
    Set<String> selected = PermissionCatalog.defaults(role);
    var stored = permissions.findByUserId(user.getId());
    stored.filter(row -> role.equals(row.role()))
        .ifPresent(row -> selected.removeAll(Arrays.asList(row.denied().split(","))));
    return new PermissionSnapshot(user.getId(), role, PermissionCatalog.items(role), selected,
        stored.map(row -> row.revision()).orElse(0L));
  }

  @Override
  public boolean allowed(User user, String code) {
    return "ADMIN".equals(role(user)) || snapshot(user).permissions().contains(code);
  }

  @Override
  public Set<Integer> blockedConsultants() {
    Set<Integer> blocked = new HashSet<>();
    for (var row : permissions.findByRole("CONSULTANT")) {
      if (Arrays.asList(row.denied().split(",")).contains("CONSULT_CHAT")) blocked.add(row.userId());
    }
    return blocked;
  }

  @Override
  public void require(User user, String code, Long requestId) {
    if (!allowed(user, code)) {
      audit.denied(user, null, requestId, code);
      throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này");
    }
  }

  @Override
  public PermissionSnapshot read(int id) {
    User actor = admin(id);
    var snapshot = snapshot(target(id));
    audit.record(actor, id, null, "VIEW_PERMISSIONS", "OK", null);
    return snapshot;
  }

  private User target(int id) {
    User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
    if ("ADMIN".equals(role(user))) throw new ForbiddenException("Không thể sửa quyền quản trị viên");
    return user;
  }

  @Override
  @Transactional
  public PermissionSnapshot update(int id, long version, Set<String> selected, String reason) {
    User actor = admin(id);
    User user = target(id);
    var previous = snapshot(user);
    PermissionCatalog.validate(previous.role(), selected);
    if (version != previous.version()) throw conflict();
    Set<String> denied = PermissionCatalog.defaults(previous.role());
    denied.removeAll(selected);
    String csv = String.join(",", denied);
    Instant now = Instant.now();
    if (version == 0) {
      try {
        permissions.insert(id, previous.role(), csv, actor.getId(), now);
      } catch (org.springframework.dao.DataIntegrityViolationException concurrentInsert) {
        throw conflict();
      }
    } else if (!permissions.updateIfCurrent(id, previous.role(), csv, actor.getId(), now, version)) {
      throw conflict();
    }
    audit.record(actor, id, null, "UPDATE_PERMISSIONS", "OK",
        previous.permissions() + " → " + new TreeSet<>(selected) + " · " + reason.trim());
    if (previous.permissions().contains("CONSULT_CHAT") != selected.contains("CONSULT_CHAT")) {
      syncChat(id, denied.contains("CONSULT_CHAT"));
    }
    return new PermissionSnapshot(id, previous.role(), previous.catalog(), selected, version + 1);
  }

  private DuplicateResourceException conflict() {
    return new DuplicateResourceException("Quyền đã thay đổi. Hãy tải lại trước khi lưu.");
  }

  private void syncChat(int id, boolean blocked) {
    if (firebase.isEmpty()) return;
    try {
      FirebaseDatabase.getInstance(firebase.get()).getReference("chatBlocked/lcm-user-" + id)
          .setValueAsync(blocked).get(8, TimeUnit.SECONDS);
    } catch (Exception ex) {
      throw new ChatUnavailableException("Không đồng bộ được quyền chat tư vấn. Vui lòng thử lại.");
    }
  }
}
