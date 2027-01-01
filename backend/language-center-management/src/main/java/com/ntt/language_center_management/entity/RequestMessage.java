package com.ntt.language_center_management.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Read model. Writes go through the JDBC repository. */
@Entity
@Immutable
@Table(name = "request_messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class RequestMessage {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "request_id", nullable = false)
  private ServiceRequest request;

  @Column(name = "sender_id", nullable = false)
  private Integer senderId;

  @Column(name = "sender_name", nullable = false, length = 150)
  private String senderName;

  @Column(name = "sender_role", nullable = false, length = 32)
  private String senderRole;

  @Column(name = "body", nullable = false, length = 2000)
  private String body;

  @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP(3)")
  private Instant createdAt;
}
