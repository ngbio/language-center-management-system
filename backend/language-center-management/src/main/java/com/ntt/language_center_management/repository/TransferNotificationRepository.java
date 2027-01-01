package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.repository.projection.TransferNotice;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TransferNotificationRepository {
  private final JdbcTemplate db;

  public List<TransferNotice> findUndelivered(long cursor) {
    return db.query("""
        SELECT r.id,r.student_user_id,r.status,r.decision_reason,c.class_name
        FROM service_requests r LEFT JOIN courseclass c ON c.id=r.target_class_id
        LEFT JOIN notification n ON n.dedup_key=CONCAT('transfer-decision-',r.id)
        WHERE r.id>? AND r.status IN ('COMPLETED','REJECTED','EXPIRED') AND n.dedup_key IS NULL
        ORDER BY r.id LIMIT 100
        """, (rs, row) -> new TransferNotice(rs.getLong(1), rs.getInt(2), rs.getString(3),
            rs.getString(4), rs.getString(5)), cursor);
  }

  public void insert(long id, int owner, String title, String content) {
    db.update("""
        INSERT INTO notification(user_id,title,content,notification_type,dedup_key,is_read,created_at)
        VALUES (?,?,?,'ENROLLMENT',?,false,CURRENT_TIMESTAMP)
        """, owner, title, content, "transfer-decision-" + id);
  }
}
