package com.ntt.language_center_management.entity;

import com.ntt.language_center_management.enums.RefundStatus;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import java.math.BigDecimal;
import java.util.Date;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "refund")
@Getter
@Setter
public class Refund {
  @Setter(AccessLevel.NONE)
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;
  @ManyToOne(optional = false) @JoinColumn(name = "enrollment_id")
  private Enrollment enrollment;
  @ManyToOne(optional = false) @JoinColumn(name = "payment_id")
  private Payment payment;
  @ManyToOne(optional = false) @JoinColumn(name = "processed_by")
  private User processedBy;
  @Column(name = "refund_code", nullable = false, unique = true, length = 100)
  private String refundCode;
  @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
  private String idempotencyKey;
  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal amount;
  @Column(nullable = false, length = 20)
  @Enumerated(EnumType.STRING)
  private RefundStatus status;
  @Column(name = "gateway_refund_id", length = 150)
  private String gatewayRefundId;
  @Column(name = "error_message", length = 500)
  private String errorMessage;
  @Column(nullable = false, length = 500)
  private String reason;
  @Column(name = "created_at", nullable = false) @Temporal(TemporalType.TIMESTAMP)
  private Date createdAt;
  @Column(name = "completed_at") @Temporal(TemporalType.TIMESTAMP)
  private Date completedAt;
}
