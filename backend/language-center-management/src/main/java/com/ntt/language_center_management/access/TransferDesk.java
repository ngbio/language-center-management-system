package com.ntt.language_center_management.access;

import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.enums.*;
import com.ntt.language_center_management.exception.*;
import com.ntt.language_center_management.repository.EnrollmentRepository;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.ntt.language_center_management.access.AccountAccess.role;

@Service
@Transactional
public class TransferDesk {
  private final JdbcTemplate db;
  private final AccountAccess access;
  private final AuditTrail audit;
  private final EnrollmentRepository enrollments;

  public TransferDesk(JdbcTemplate db, AccountAccess access, AuditTrail audit, EnrollmentRepository enrollments) {
    this.db = db;
    this.access = access;
    this.audit = audit;
    this.enrollments = enrollments;
  }

  private boolean student(User actor) {
    return "STUDENT".equals(role(actor));
  }

  private User require(String code, Long id) {
    User actor = access.actor();
    access.require(actor, code, id);
    return actor;
  }

  private long insert(String sql, Object... values) {
    var key = new GeneratedKeyHolder();
    db.update(connection -> {
      var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
      for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
      return statement;
    }, key);
    return Objects.requireNonNull(key.getKey()).longValue();
  }

  public long create(int eid, String reason) {
    User actor = require("REQUEST_CREATE", null);
    var enrollment = enrollments.lockById(eid).orElseThrow(this::missing);
    if (!student(actor) || !actor.getId().equals(enrollment.getStudentId().getUserId().getId())) {
      audit.denied(actor, null, null, "REQUEST_CREATE");
      throw missing();
    }
    var source = enrollment.getCourseClassId();
    if (enrollment.getEnrollmentStatus() != EnrollmentStatus.CONFIRMED
        || !Set.of(ClassStatus.OPEN, ClassStatus.FULL).contains(source.getStatus())
        || !source.getStartDate().after(new Date())
        || (enrollment.getPaymentStatus() == EnrollmentPaymentStatus.PENDING
            && enrollment.getPaymentDeadline().before(new Date()))) {
      throw new IllegalArgumentException("Đăng ký đã hết hạn hoặc lớp không còn nhận yêu cầu chuyển");
    }
    var open = db.queryForList("SELECT id FROM service_requests WHERE open_enrollment_id=?", Long.class, eid);
    if (!open.isEmpty()) return open.get(0);
    long id = insert("""
        INSERT INTO service_requests(student_user_id,enrollment_id,source_class_id,open_enrollment_id,
        status,reason,internal_note,created_at) VALUES (?,?,?,?,'PENDING',?,'',?)
        """, actor.getId(), eid, source.getId(), eid, reason.trim(), Timestamp.from(Instant.now()));
    audit.record(actor, actor.getId(), id, "REQUEST_CREATE", "OK", "PENDING · enrollment=" + eid);
    return id;
  }

  private ResourceNotFoundException missing() {
    return new ResourceNotFoundException("Không tìm thấy phiếu hoặc đăng ký");
  }

  private record Ticket(long id, int owner, String status, long version, String note) {}

  private Ticket ticket(User actor, long id, boolean write) {
    var rows = db.query("SELECT * FROM service_requests WHERE id=?" + (write ? " FOR UPDATE" : ""),
        (rs, row) -> new Ticket(id, rs.getInt("student_user_id"), rs.getString("status"),
            rs.getLong("revision"), rs.getString("internal_note")), id);
    if (rows.isEmpty() || (student(actor) && rows.get(0).owner() != actor.getId())) {
      audit.denied(actor, null, id, "REQUEST_ACCESS");
      throw missing();
    }
    var item = rows.get(0);
    if (write && !"PENDING".equals(item.status())) {
      throw new DuplicateResourceException("Phiếu đã đóng hoặc thay đổi trạng thái");
    }
    return item;
  }

  public List<Map<String, Object>> list(Long id, Long before) {
    var actor = require("REQUEST_VIEW", id);
    Ticket item = id == null ? null : ticket(actor, id, false);
    String sql = """
        SELECT r.id, r.enrollment_id, r.status, r.revision, r.reason, r.created_at,
               u.full_name, c.class_name
        FROM service_requests r JOIN `user` u ON u.id=r.student_user_id
        JOIN courseclass c ON c.id=r.source_class_id WHERE 1=1
        """;
    List<Object> args = new ArrayList<>();
    if (student(actor)) { sql += " AND r.student_user_id=?"; args.add(actor.getId()); }
    if (id != null) { sql += " AND r.id=?"; args.add(id); }
    if (before != null) { sql += " AND r.id<?"; args.add(before); }
    var rows = db.queryForList(sql + " ORDER BY r.id DESC LIMIT 30", args.toArray());
    if (item != null && !student(actor) && !rows.isEmpty()) rows.get(0).put("internal_note", item.note());
    audit.record(actor, item == null ? null : item.owner(), id, "REQUEST_VIEW", "OK", null);
    return rows;
  }

  public void change(long id, long version, String note) {
    String action = note == null ? "REQUEST_WITHDRAW" : "REQUEST_EDIT";
    User actor = require(action, id);
    var item = ticket(actor, id, true);
    if (item.version() != version) throw new DuplicateResourceException("Phiếu đã thay đổi. Hãy tải lại.");
    if (note == null) {
      db.update("UPDATE service_requests SET status='CANCELLED', open_enrollment_id=NULL, revision=revision+1 WHERE id=?", id);
    } else {
      db.update("UPDATE service_requests SET internal_note=?, revision=revision+1 WHERE id=?", note.trim(), id);
    }
    audit.record(actor, item.owner(), id, action, "OK",
        note == null ? "PENDING → CANCELLED" : item.note() + " → " + note.trim());
  }

  public List<Map<String, Object>> messages(long id, Long before, Long after) {
    User actor = require("REQUEST_CHAT", id);
    var item = ticket(actor, id, false);
    if (before != null && after != null) throw new IllegalArgumentException("Chỉ chọn một mốc tin nhắn");
    var rows = db.queryForList("""
        SELECT id, sender_name, sender_role, body, created_at FROM request_messages
        WHERE request_id=? AND id<? AND id>?
        """ + (after == null ? " ORDER BY id DESC" : " ORDER BY id") + " LIMIT 40",
        id, before == null ? Long.MAX_VALUE : before, after == null ? 0L : after);
    if (after == null) Collections.reverse(rows);
    if (after == null || !rows.isEmpty()) audit.record(actor, item.owner(), id, "READ_MESSAGES", "OK", null);
    return rows;
  }

  public long send(long id, String body) {
    User actor = require("REQUEST_CHAT", id);
    var item = ticket(actor, id, true);
    long key = insert("""
        INSERT INTO request_messages(request_id,sender_id,sender_name,sender_role,body,created_at)
        VALUES (?,?,?,?,?,?)
        """, id, actor.getId(), actor.getFullName(), role(actor), body.trim(), Timestamp.from(Instant.now()));
    audit.record(actor, item.owner(), id, "SEND_MESSAGE", "OK", "message=" + key);
    return key;
  }
}
