package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Read model. The access services own writes and revision checks through JDBC. */
@Entity
@Immutable
@Table(name = "account_permissions")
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

  protected AccountPermission() {}

  public Integer getUserId() { return userId; }
  public String getRoleCode() { return roleCode; }
  public String getDenialsCsv() { return denialsCsv; }
  public Long getRevision() { return revision; }
  public Integer getChangedBy() { return changedBy; }
  public Instant getChangedAt() { return changedAt; }
}
