package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Read model. The access services own writes and revision checks through JDBC. */
@Entity
@Immutable
@Table(name = "service_requests")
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

  protected ServiceRequest() {}

  public Long getId() { return id; }
  public Integer getStudentUserId() { return studentUserId; }
  public Integer getEnrollmentId() { return enrollmentId; }
  public Integer getSourceClassId() { return sourceClassId; }
  public Integer getOpenEnrollmentId() { return openEnrollmentId; }
  public String getStatus() { return status; }
  public String getReason() { return reason; }
  public String getInternalNote() { return internalNote; }
  public Long getRevision() { return revision; }
  public Instant getCreatedAt() { return createdAt; }
}
