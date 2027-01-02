package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "service_requests")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class ServiceRequest {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "student_user_id", nullable = false)
  private Integer studentUserId;

  @Column(name = "enrollment_id", nullable = false)
  private Integer enrollmentId;

  @Column(name = "source_class_id", nullable = false)
  private Integer sourceClassId;

  @Column(name = "open_enrollment_id", unique = true)
  private Integer openEnrollmentId;

  @Column(name = "status", nullable = false, length = 24)
  private String status;

  @Column(name = "reason", nullable = false, length = 500)
  private String reason;

  @Column(name = "internal_note", nullable = false, length = 2000)
  private String internalNote;

  @Column(name = "revision", nullable = false)
  private Long revision;

  @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP(3)")
  private Instant createdAt;

  @Column(name = "target_class_id")
  private Integer targetClassId;
  @Column(name = "decided_by")
  private Integer decidedBy;
  @Column(name = "decided_at", columnDefinition = "TIMESTAMP(3)")
  private Instant decidedAt;
  @Column(name = "decision_reason", length = 500)
  private String decisionReason;

  public ServiceRequest(int owner, int enrollment, int source, int target, String reason) {
    studentUserId = owner;
    enrollmentId = enrollment;
    openEnrollmentId = enrollment;
    sourceClassId = source;
    targetClassId = target;
    status = "PENDING";
    this.reason = reason;
    internalNote = "";
    revision = 0L;
    createdAt = Instant.now();
  }

  public void close(String status, Integer actorId, String reason) {
    this.status = status;
    decidedBy = actorId;
    decidedAt = Instant.now();
    decisionReason = reason;
    openEnrollmentId = null;
    revision++;
  }

  public void withdraw() {
    status = "CANCELLED";
    openEnrollmentId = null;
    revision++;
  }

  public void updateNote(String note) {
    internalNote = note;
    revision++;
  }
}
