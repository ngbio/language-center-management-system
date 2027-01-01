package com.ntt.language_center_management.entity;

import com.ntt.language_center_management.enums.SystemLogLevel;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "system_logs")
@Getter
@Setter
public class SystemLog {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(nullable = false, length = 10) @Enumerated(EnumType.STRING) private SystemLogLevel level;
  @Column(name = "event_type", nullable = false, length = 50) private String eventType;
  @Column(nullable = false, length = 500) private String message;
  @Column(name = "request_id", length = 36) private String requestId;
  @Column(name = "actor_email", length = 150) private String actorEmail;
  @Column(name = "http_method", length = 10) private String httpMethod;
  @Column(name = "request_path", length = 255) private String requestPath;
  @Column(name = "http_status") private Integer httpStatus;
  @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
}
