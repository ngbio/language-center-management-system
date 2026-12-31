package com.ntt.language_center_management.access;

import com.ntt.language_center_management.entity.User;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditTrail {
  private final JdbcTemplate db;

  public AuditTrail(JdbcTemplate db) {
    this.db = db;
  }

  public void record(User actor, Integer target, Long request, String action, String result, String detail) {
    db.update("""
        INSERT INTO business_audit
        (actor_id, actor_name, target_user_id, request_id, action_code, result_code, detail, happened_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """, actor.getId(), actor.getFullName(), target, request, action, result, detail, Timestamp.from(Instant.now()));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void denied(User actor, Integer target, Long request, String action) {
    record(actor, target, request, action, "DENIED", null);
  }

  public List<Map<String, Object>> list(Integer actor, Integer target, Long request, String action,
      String result, Instant from, Instant to, Long before) {
    StringBuilder sql = new StringBuilder("""
        SELECT id, actor_id, actor_name, target_user_id, request_id, action_code,
               result_code, detail, happened_at FROM business_audit WHERE 1=1
        """);
    var args = new MapSqlParameterSource();
    if (actor != null) { sql.append(" AND actor_id=:actor"); args.addValue("actor", actor); }
    if (target != null) { sql.append(" AND target_user_id=:target"); args.addValue("target", target); }
    if (request != null) { sql.append(" AND request_id=:request"); args.addValue("request", request); }
    if (action != null && !action.isBlank()) { sql.append(" AND action_code=:action"); args.addValue("action", action); }
    if (result != null && !result.isBlank()) { sql.append(" AND result_code=:result"); args.addValue("result", result); }
    if (from != null) { sql.append(" AND happened_at>=:from"); args.addValue("from", Timestamp.from(from)); }
    if (to != null) { sql.append(" AND happened_at<=:to"); args.addValue("to", Timestamp.from(to)); }
    if (before != null) { sql.append(" AND id<:before"); args.addValue("before", before); }
    return new NamedParameterJdbcTemplate(db).queryForList(sql + " ORDER BY id DESC LIMIT 50", args);
  }
}
