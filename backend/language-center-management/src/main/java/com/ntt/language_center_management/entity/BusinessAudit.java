package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "business_audit")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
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

  public BusinessAudit(int actorId, String actorName, Integer target, Long request,
      String action, String result, String detail) {
    this.actorId = actorId;
    this.actorName = actorName;
    targetUserId = target;
    requestId = request;
    actionCode = action;
    resultCode = result;
    this.detail = detail;
    happenedAt = Instant.now();
  }
}
