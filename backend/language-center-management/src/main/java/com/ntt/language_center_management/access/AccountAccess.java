package com.ntt.language_center_management.access;

import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.exception.*;
import com.ntt.language_center_management.repository.UserRepository;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountAccess {
  public record Snapshot(int userId, String role, List<PermissionCatalog.Item> catalog,
      Set<String> permissions, long version) {}

  private final UserRepository users;
  private final JdbcTemplate db;
  private final AuditTrail audit;
  private final Optional<FirebaseApp> firebase;

  public AccountAccess(UserRepository users, JdbcTemplate db, AuditTrail audit, Optional<FirebaseApp> firebase) {
    this.users = users;
    this.db = db;
    this.audit = audit;
    this.firebase = firebase;
  }

  public User actor() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null) throw new UnauthorizedException("Cần đăng nhập");
    return users.findByEmailIgnoreCase(auth.getName())
        .orElseThrow(() -> new UnauthorizedException("Tài khoản không tồn tại"));
  }

  public static String role(User user) {
    return user.getRoleId().getRoleCode();
  }

  public User admin(Integer target) {
    User actor = actor();
    if (!"ADMIN".equals(role(actor))) {
      audit.denied(actor, target, null, "MANAGE_PERMISSIONS");
      throw new ForbiddenException("Chỉ quản trị viên được quản lý quyền");
    }
    return actor;
  }

  public void deniedRoute(String method, String path) {
    // Spring Security rejects wrong roles before MVC handlers are reached.
    String action = path.contains("/permissions") ? "MANAGE_PERMISSIONS"
        : path.contains("/requests") ? "REQUEST_ACCESS" : "API_ACCESS";
    audit.denied(actor(), null, null, action + "_" + method);
  }

  public Snapshot snapshot(User user) {
    String role = role(user);
    if ("ADMIN".equals(role)) return new Snapshot(user.getId(), role, List.of(), Set.of(), 0);
    Set<String> selected = PermissionCatalog.defaults(role);
    var versions = db.query("SELECT role_code, denials_csv, revision FROM account_permissions WHERE user_id=?",
        (rs, row) -> {
          if (role.equals(rs.getString(1))) selected.removeAll(Arrays.asList(rs.getString(2).split(",")));
          return rs.getLong(3);
        }, user.getId());
    return new Snapshot(user.getId(), role, PermissionCatalog.items(role), selected,
        versions.isEmpty() ? 0 : versions.get(0));
  }

  public boolean allowed(User user, String code) {
    return "ADMIN".equals(role(user)) || snapshot(user).permissions().contains(code);
  }

  public Set<Integer> blockedConsultants() {
    Set<Integer> blocked = new HashSet<>();
    db.query("SELECT user_id, denials_csv FROM account_permissions WHERE role_code='CONSULTANT'", rs -> {
      if (Arrays.asList(rs.getString(2).split(",")).contains("CONSULT_CHAT")) blocked.add(rs.getInt(1));
    });
    return blocked;
  }

  public void require(User user, String code, Long requestId) {
    if (!allowed(user, code)) {
      audit.denied(user, null, requestId, code);
      throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này");
    }
  }

  public Snapshot read(int id) {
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

  @Transactional
  public Snapshot update(int id, long version, Set<String> selected, String reason) {
    User actor = admin(id);
    User user = target(id);
    var previous = snapshot(user);
    PermissionCatalog.validate(previous.role(), selected);
    if (version != previous.version()) throw conflict();
    Set<String> denied = PermissionCatalog.defaults(previous.role());
    denied.removeAll(selected);
    String csv = String.join(",", denied);
    Timestamp now = Timestamp.from(Instant.now());
    if (version == 0) {
      try {
        db.update("""
            INSERT INTO account_permissions(user_id, role_code, denials_csv, revision, changed_by, changed_at)
            VALUES (?,?,?,1,?,?)
            """, id, previous.role(), csv, actor.getId(), now);
      } catch (org.springframework.dao.DuplicateKeyException concurrentInsert) {
        throw conflict();
      }
    } else if (db.update("""
          UPDATE account_permissions SET role_code=?, denials_csv=?, revision=revision+1, changed_by=?, changed_at=?
          WHERE user_id=? AND revision=?
          """, previous.role(), csv, actor.getId(), now, id, version) != 1) {
      throw conflict();
    }
    audit.record(actor, id, null, "UPDATE_PERMISSIONS", "OK",
        previous.permissions() + " → " + new TreeSet<>(selected) + " · " + reason.trim());
    if (previous.permissions().contains("CONSULT_CHAT") != selected.contains("CONSULT_CHAT")) {
      syncChat(id, denied.contains("CONSULT_CHAT"));
    }
    return new Snapshot(id, previous.role(), previous.catalog(), selected, version + 1);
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
