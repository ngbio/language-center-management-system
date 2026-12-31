package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Read model. The access services own writes and revision checks through JDBC. */
@Entity
@Immutable
@Table(name = "business_audit")
public class BusinessAudit {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "actor_id", nullable = false)
  private Integer actorId;

  @Column(name = "actor_name", nullable = false, length = 150)
  private String actorName;

  @Column(name = "target_user_id")
  private Integer targetUserId;

  @Column(name = "request_id")
  private Long requestId;

  @Column(name = "action_code", nullable = false, length = 80)
  private String actionCode;

  @Column(name = "result_code", nullable = false, length = 16)
  private String resultCode;

  @Column(name = "detail", columnDefinition = "TEXT")
  private String detail;

  @Column(name = "happened_at", nullable = false, columnDefinition = "TIMESTAMP(3)")
  private Instant happenedAt;

  protected BusinessAudit() {}

  public Long getId() { return id; }
  public Integer getActorId() { return actorId; }
  public String getActorName() { return actorName; }
  public Integer getTargetUserId() { return targetUserId; }
  public Long getRequestId() { return requestId; }
  public String getActionCode() { return actionCode; }
  public String getResultCode() { return resultCode; }
  public String getDetail() { return detail; }
  public Instant getHappenedAt() { return happenedAt; }
}
