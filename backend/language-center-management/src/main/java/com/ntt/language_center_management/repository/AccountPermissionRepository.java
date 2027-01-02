package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.entity.AccountPermission;
import com.ntt.language_center_management.repository.projection.StoredPermissions;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class AccountPermissionRepository {
  private final EntityManager em;

  public Optional<StoredPermissions> findByUserId(int userId) {
    return em.createQuery("""
        select p.userId, p.roleCode, p.denialsCsv, p.revision
        from AccountPermission p where p.userId = :userId
        """, StoredPermissions.class).setParameter("userId", userId).getResultList().stream().findFirst();
  }

  public List<StoredPermissions> findByRole(String role) {
    return em.createQuery("""
        select p.userId, p.roleCode, p.denialsCsv, p.revision
        from AccountPermission p where p.roleCode = :role
        """, StoredPermissions.class).setParameter("role", role).getResultList();
  }

  @Transactional
  public void insert(int userId, String role, String denied, int actorId, Instant now) {
    em.persist(new AccountPermission(userId, role, denied, actorId, now));
    em.flush();
  }

  @Transactional
  public boolean updateIfCurrent(int userId, String role, String denied, int actorId, Instant now, long version) {
    return em.createQuery("""
        update AccountPermission p set p.roleCode = :role, p.denialsCsv = :denied,
          p.revision = p.revision + 1, p.changedBy = :actor, p.changedAt = :now
        where p.userId = :id and p.revision = :version
        """).setParameter("role", role).setParameter("denied", denied)
        .setParameter("actor", actorId).setParameter("now", now)
        .setParameter("id", userId).setParameter("version", version).executeUpdate() == 1;
  }
}
