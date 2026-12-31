-- MySQL / TiDB. Apply before starting the PQ build. Existing accounts use role defaults.
CREATE TABLE IF NOT EXISTS account_permissions (
  user_id INT PRIMARY KEY,
  role_code VARCHAR(32) NOT NULL,
  denials_csv VARCHAR(2000) NOT NULL,
  revision BIGINT NOT NULL,
  changed_by INT NOT NULL,
  changed_at TIMESTAMP(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS business_audit (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  actor_id INT NOT NULL,
  actor_name VARCHAR(150) NOT NULL,
  target_user_id INT,
  request_id BIGINT,
  action_code VARCHAR(80) NOT NULL,
  result_code VARCHAR(16) NOT NULL,
  detail TEXT,
  happened_at TIMESTAMP(3) NOT NULL,
  INDEX audit_actor (actor_id, happened_at),
  INDEX audit_target (target_user_id, happened_at),
  INDEX audit_request (request_id, happened_at),
  INDEX audit_time (happened_at)
);

CREATE TABLE IF NOT EXISTS service_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_user_id INT NOT NULL,
  enrollment_id INT NOT NULL,
  source_class_id INT NOT NULL,
  open_enrollment_id INT UNIQUE,
  status VARCHAR(24) NOT NULL,
  reason VARCHAR(500) NOT NULL,
  internal_note VARCHAR(2000) NOT NULL,
  revision BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMP(3) NOT NULL,
  INDEX request_owner (student_user_id, id)
);

CREATE TABLE IF NOT EXISTS request_messages (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NOT NULL,
  sender_id INT NOT NULL,
  sender_name VARCHAR(150) NOT NULL,
  sender_role VARCHAR(32) NOT NULL,
  body VARCHAR(2000) NOT NULL,
  created_at TIMESTAMP(3) NOT NULL,
  INDEX message_page (request_id, id),
  FOREIGN KEY (request_id) REFERENCES service_requests(id)
);
