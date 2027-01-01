package com.ntt.language_center_management.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RequestMessageRepository {
  private final JdbcTemplate db;

  public List<Map<String, Object>> findPage(long id, Long before, Long after) {
    return db.queryForList("""
        SELECT id, sender_name, sender_role, body, created_at FROM request_messages
        WHERE request_id=? AND id<? AND id>?
        """ + (after == null ? " ORDER BY id DESC" : " ORDER BY id") + " LIMIT 40",
        id, before == null ? Long.MAX_VALUE : before, after == null ? 0L : after);
  }

  public long insert(long id, int sender, String name, String role, String body) {
    return JdbcInsert.returningId(db, """
        INSERT INTO request_messages(request_id,sender_id,sender_name,sender_role,body,created_at)
        VALUES (?,?,?,?,?,?)
        """, id, sender, name, role, body, Timestamp.from(Instant.now()));
  }
}
