package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.repository.projection.StoredPermissions;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AccountPermissionRepository {
  private final JdbcTemplate db;

  public Optional<StoredPermissions> findByUserId(int userId) {
    return db.query("SELECT role_code, denials_csv, revision FROM account_permissions WHERE user_id=?",
        (rs, row) -> new StoredPermissions(userId, rs.getString(1), rs.getString(2), rs.getLong(3)), userId)
        .stream().findFirst();
  }

  public List<StoredPermissions> findByRole(String role) {
    return db.query("SELECT user_id, denials_csv, revision FROM account_permissions WHERE role_code=?",
        (rs, row) -> new StoredPermissions(rs.getInt(1), role, rs.getString(2), rs.getLong(3)), role);
  }

  public void insert(int userId, String role, String denied, int actorId, Instant now) {
    db.update("""
        INSERT INTO account_permissions(user_id, role_code, denials_csv, revision, changed_by, changed_at)
        VALUES (?,?,?,1,?,?)
        """, userId, role, denied, actorId, Timestamp.from(now));
  }

  public boolean updateIfCurrent(int userId, String role, String denied, int actorId, Instant now, long version) {
    return db.update("""
        UPDATE account_permissions SET role_code=?, denials_csv=?, revision=revision+1, changed_by=?, changed_at=?
        WHERE user_id=? AND revision=?
        """, role, denied, actorId, Timestamp.from(now), userId, version) == 1;
  }
}
