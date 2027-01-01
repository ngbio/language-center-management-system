package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.repository.projection.OpenTransferRequest;
import com.ntt.language_center_management.repository.projection.TransferTicket;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ServiceRequestRepository {
  private final JdbcTemplate db;

  public Optional<TransferTicket> findById(long id, boolean write) {
    String sql = """
        SELECT student_user_id, status, revision, internal_note, enrollment_id, source_class_id, target_class_id
        FROM service_requests WHERE id=?
        """;
    return db.query(sql + (write ? " FOR UPDATE" : ""),
        (rs, row) -> new TransferTicket(id, rs.getInt("student_user_id"), rs.getString("status"),
            rs.getLong("revision"), rs.getString("internal_note"), rs.getInt("enrollment_id"),
            rs.getInt("source_class_id"), rs.getObject("target_class_id", Integer.class)), id).stream().findFirst();
  }

  public Optional<OpenTransferRequest> findOpen(int eid) {
    return db.query("SELECT id, target_class_id FROM service_requests WHERE open_enrollment_id=?",
        (rs, row) -> new OpenTransferRequest(rs.getLong(1), rs.getObject(2, Integer.class)), eid).stream().findFirst();
  }

  public boolean hasPendingTransaction(int eid) {
    return !db.queryForList("""
        SELECT 1 FROM payment WHERE enrollment_id=? AND status='PENDING'
        UNION ALL
        SELECT 1 FROM refund WHERE enrollment_id=? AND status='PENDING'
        LIMIT 1
        """, Integer.class, eid, eid).isEmpty();
  }

  public List<Map<String, Object>> findSchedule(int classId) {
    return db.queryForList("""
        SELECT day_of_week, start_time, end_time FROM classschedule
        WHERE course_class_id=? ORDER BY day_of_week, start_time
        """, classId);
  }

  public long insert(int owner, int eid, int sourceId, int targetId, String reason) {
    return JdbcInsert.returningId(db, """
        INSERT INTO service_requests(student_user_id,enrollment_id,source_class_id,target_class_id,open_enrollment_id,
        status,reason,internal_note,created_at,revision) VALUES (?,?,?,?,?,'PENDING',?,'',?,0)
        """, owner, eid, sourceId, targetId, eid, reason, Timestamp.from(Instant.now()));
  }

  public void close(long id, String status, Integer actorId, String reason) {
    db.update("""
        UPDATE service_requests SET status=?, decided_by=?, decided_at=?, decision_reason=?,
        open_enrollment_id=NULL, revision=revision+1 WHERE id=?
        """, status, actorId, Timestamp.from(Instant.now()), reason, id);
  }

  public void withdraw(long id) {
    db.update("UPDATE service_requests SET status='CANCELLED', open_enrollment_id=NULL, revision=revision+1 WHERE id=?", id);
  }

  public void updateNote(long id, String note) {
    db.update("UPDATE service_requests SET internal_note=?, revision=revision+1 WHERE id=?", note, id);
  }

  public List<Map<String, Object>> findPage(Integer owner, Long id, Long before) {
    String sql = """
        SELECT r.id, r.enrollment_id, r.status, r.revision, r.reason, r.created_at,
               u.full_name, c.class_name, r.target_class_id, d.class_name AS target_class_name,
               d.class_code AS target_class_code, d.start_date AS target_start_date,
               r.decided_at, r.decision_reason, reviewer.full_name AS decided_by_name
        FROM service_requests r JOIN `user` u ON u.id=r.student_user_id
        JOIN courseclass c ON c.id=r.source_class_id LEFT JOIN courseclass d ON d.id=r.target_class_id
        LEFT JOIN `user` reviewer ON reviewer.id=r.decided_by WHERE 1=1
        """;
    List<Object> args = new ArrayList<>();
    if (owner != null) { sql += " AND r.student_user_id=?"; args.add(owner); }
    if (id != null) { sql += " AND r.id=?"; args.add(id); }
    if (before != null) { sql += " AND r.id<?"; args.add(before); }
    return db.queryForList(sql + " ORDER BY r.id DESC LIMIT 30", args.toArray());
  }

  public List<Long> findExpiryCandidates(LocalDate today) {
    return db.queryForList("""
        SELECT r.id FROM service_requests r
        LEFT JOIN enrollment e ON e.id=r.enrollment_id
        LEFT JOIN courseclass s ON s.id=r.source_class_id
        LEFT JOIN courseclass t ON t.id=r.target_class_id
        WHERE r.status='PENDING' AND r.target_class_id IS NOT NULL AND
          (e.id IS NULL OR e.course_class_id<>r.source_class_id OR e.enrollment_status<>'CONFIRMED'
          OR e.payment_status<>'PAID' OR s.id IS NULL OR t.id IS NULL
          OR s.status NOT IN ('OPEN','FULL') OR t.status NOT IN ('OPEN','FULL')
          OR s.start_date<=? OR t.start_date<=?)
        """, Long.class, today, today);
  }
}
