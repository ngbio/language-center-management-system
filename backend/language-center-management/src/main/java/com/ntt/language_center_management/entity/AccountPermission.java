package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "account_permissions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class AccountPermission {
  @Id
  @Column(name = "user_id", nullable = false)
  private Integer userId;

  @Column(name = "role_code", nullable = false, length = 32)
  private String roleCode;

  @Column(name = "denials_csv", nullable = false, length = 2000)
  private String denialsCsv;

  @Column(name = "revision", nullable = false)
  private Long revision;

  @Column(name = "changed_by", nullable = false)
  private Integer changedBy;

  @Column(name = "changed_at", nullable = false, columnDefinition = "TIMESTAMP(3)")
  private Instant changedAt;

  public AccountPermission(int userId, String role, String denied, int actorId, Instant now) {
    this.userId = userId;
    roleCode = role;
    denialsCsv = denied;
    revision = 1L;
    changedBy = actorId;
    changedAt = now;
  }
}
