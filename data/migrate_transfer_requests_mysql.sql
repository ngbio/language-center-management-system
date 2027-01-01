-- Apply once after migrate_user_permissions_mysql.sql in LanguageCenterDB.
ALTER TABLE service_requests
  ADD COLUMN target_class_id INT;
ALTER TABLE service_requests ADD COLUMN decided_by INT;
ALTER TABLE service_requests ADD COLUMN decided_at TIMESTAMP(3) NULL;
ALTER TABLE service_requests ADD COLUMN decision_reason VARCHAR(500);
