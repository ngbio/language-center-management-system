package com.ntt.language_center_management.service.impl;

import com.ntt.language_center_management.dto.request.TransferEnrollmentRequest;
import com.ntt.language_center_management.dto.response.TransferOption;
import com.ntt.language_center_management.entity.Courseclass;
import com.ntt.language_center_management.entity.Enrollment;
import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.enums.*;
import com.ntt.language_center_management.exception.*;
import com.ntt.language_center_management.policy.EnrollmentTransferPolicy;
import com.ntt.language_center_management.repository.CourseClassRepository;
import com.ntt.language_center_management.repository.EnrollmentRepository;
import com.ntt.language_center_management.repository.RequestMessageRepository;
import com.ntt.language_center_management.repository.ServiceRequestRepository;
import com.ntt.language_center_management.repository.projection.TransferTicket;
import com.ntt.language_center_management.service.AuditService;
import com.ntt.language_center_management.service.EnrollmentService;
import com.ntt.language_center_management.service.PermissionService;
import com.ntt.language_center_management.service.TransferRequestService;
import com.ntt.language_center_management.validation.EnrollmentValidationContext;
import com.ntt.language_center_management.validation.EnrollmentValidationPipelines;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import static com.ntt.language_center_management.service.PermissionService.role;

@Service
@Transactional
@RequiredArgsConstructor
public class TransferRequestServiceImpl implements TransferRequestService {
  private final ServiceRequestRepository requests;
  private final RequestMessageRepository messages;
  private final PermissionService access;
  private final AuditService audit;
  private final EnrollmentRepository enrollments;
  private final CourseClassRepository classes;
  private final EnrollmentTransferPolicy policy;
  private final EnrollmentValidationPipelines pipelines;
  private final EnrollmentService enrollmentService;

  private boolean student(User actor) {
    return "STUDENT".equals(role(actor));
  }

  private User require(String code, Long id) {
    User actor = access.actor();
    access.require(actor, code, id);
    return actor;
  }

  private Enrollment owned(User actor, int eid, boolean lock) {
    var enrollment = (lock ? enrollments.lockById(eid) : enrollments.findById(eid)).orElseThrow(this::missing);
    if (!student(actor) || !actor.getId().equals(enrollment.getStudentId().getUserId().getId())) {
      audit.denied(actor, null, null, "REQUEST_CREATE");
      throw missing();
    }
    policy.validateSource(enrollment);
    checkPayments(eid);
    return enrollment;
  }

  private void checkPayments(int eid) {
    if (requests.hasPendingTransaction(eid)) throw new IllegalArgumentException("Đang chờ kết quả thanh toán hoặc hoàn tiền");
  }

  private void validateTarget(Enrollment enrollment, Courseclass target) {
    var source = enrollment.getCourseClassId();
    policy.validateDifferentClass(source.getId(), target.getId());
    pipelines.validateTransferTarget(EnrollmentValidationContext.transfer(
        enrollment.getStudentId(), source, target, enrollment.getId()));
  }

  @Override
  public List<TransferOption> options(int eid) {
    var actor = require("REQUEST_CREATE", null);
    var enrollment = owned(actor, eid, false);
    var source = enrollment.getCourseClassId();
    var options = new ArrayList<TransferOption>();
    for (var target : classes.findByCourseId_IdAndStatusOrderByStartDateAsc(source.getCourseId().getId(), ClassStatus.OPEN)) {
      if (source.getId().equals(target.getId())) continue;
      try {
        validateTarget(enrollment, target);
      } catch (IllegalArgumentException | DuplicateResourceException unavailable) {
        continue;
      }
      var schedule = requests.findSchedule(target.getId());
      options.add(new TransferOption(target.getId(), target.getClassCode(), target.getClassName(), target.getStartDate(), schedule));
    }
    return options;
  }

  @Override
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public long create(int eid, int targetId, String reason) {
    User actor = require("REQUEST_CREATE", null);
    var enrollment = owned(actor, eid, true);
    var existing = requests.findOpen(eid).orElse(null);
    if (existing != null) {
      if (existing.targetId() == null) {
        throw new DuplicateResourceException("Phiếu cũ chưa có lớp đích. Hãy rút phiếu trong Yêu cầu của tôi rồi gửi lại.");
      }
      if (Objects.equals(existing.targetId(), targetId)) return existing.id();
      throw new DuplicateResourceException("Đã có phiếu chờ duyệt. Hãy rút phiếu cũ trước khi chọn lớp khác.");
    }
    var target = classes.findById(targetId).orElseThrow(this::missing);
    validateTarget(enrollment, target);
    int sourceId = enrollment.getCourseClassId().getId();
    long id = requests.insert(actor.getId(), eid, sourceId, targetId, reason.trim());
    audit.record(actor, actor.getId(), id, "REQUEST_CREATE", "OK", "PENDING · " + sourceId + " → " + targetId);
    return id;
  }

  @Override
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public void decide(long id, long version, String decision, String reason) {
    User actor = require("TRANSFER_DECIDE", id);
    var item = ticket(actor, id, true);
    if (item.version() != version) throw new DuplicateResourceException("Phiếu đã thay đổi. Hãy tải lại.");
    boolean approve = "APPROVE".equals(decision);
    if (!approve && (!"REJECT".equals(decision) || reason == null || reason.isBlank())) {
      throw new IllegalArgumentException("Vui lòng ghi lý do từ chối");
    }
    String status = approve ? "COMPLETED" : "REJECTED";
    String result;
    if (approve) {
      if (item.target() == null) throw new IllegalArgumentException("Phiếu cũ thiếu lớp đích. Học viên cần rút và gửi lại.");
      var enrollment = enrollments.lockById(item.enrollment()).orElseThrow(this::missing);
      if (!enrollment.getStudentId().getUserId().getId().equals(item.owner())
          || !enrollment.getCourseClassId().getId().equals(item.source())) {
        throw new DuplicateResourceException("Đăng ký đã thay đổi. Hãy kiểm tra lại lớp hiện tại.");
      }
      checkPayments(item.enrollment());
      enrollmentService.transfer(item.enrollment(), new TransferEnrollmentRequest(item.target()));
      result = "Đã chuyển sang lớp " + enrollment.getCourseClassId().getClassName();
    } else {
      result = "Yêu cầu bị từ chối. " + reason.trim();
    }
    requests.close(id, status, actor.getId(), approve ? null : reason.trim());
    audit.record(actor, item.owner(), id, "TRANSFER_DECIDE", "OK",
        status + " · " + item.source() + " → " + item.target() + " · " + result);
  }

  @Override
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public void expireIfInvalid(long id) {
    var item = requests.findById(id, true).orElse(null);
    if (item == null) return;
    if (!"PENDING".equals(item.status()) || item.target() == null) return;
    var enrollment = enrollments.lockById(item.enrollment()).orElse(null);
    var target = classes.findById(item.target()).orElse(null);
    String reason;
    if (enrollment == null || !enrollment.getStudentId().getUserId().getId().equals(item.owner())
        || !enrollment.getCourseClassId().getId().equals(item.source())) {
      reason = "Đăng ký ban đầu không còn hợp lệ.";
    } else if (target == null || (target.getStatus() != ClassStatus.OPEN && target.getStatus() != ClassStatus.FULL)) {
      reason = "Lớp đích không còn nhận học viên.";
    } else {
      try {
        policy.validateSource(enrollment);
        policy.validateStart(target);
        return;
      } catch (IllegalArgumentException invalid) {
        reason = invalid.getMessage();
      }
    }
    requests.close(id, "EXPIRED", null, reason);
  }

  private ResourceNotFoundException missing() {
    return new ResourceNotFoundException("Không tìm thấy phiếu hoặc đăng ký");
  }

  private TransferTicket ticket(User actor, long id, boolean write) {
    var item = requests.findById(id, write).orElse(null);
    if (item == null || (student(actor) && item.owner() != actor.getId())) {
      audit.denied(actor, null, id, "REQUEST_ACCESS");
      throw missing();
    }
    if (write && !"PENDING".equals(item.status())) {
      throw new DuplicateResourceException("Phiếu đã đóng hoặc thay đổi trạng thái");
    }
    return item;
  }

  @Override
  public List<Map<String, Object>> list(Long id, Long before) {
    var actor = require("REQUEST_VIEW", id);
    TransferTicket item = id == null ? null : ticket(actor, id, false);
    var rows = requests.findPage(student(actor) ? actor.getId() : null, id, before);
    if (item != null && !student(actor) && !rows.isEmpty()) rows.get(0).put("internal_note", item.note());
    audit.record(actor, item == null ? null : item.owner(), id, "REQUEST_VIEW", "OK", null);
    return rows;
  }

  @Override
  public void change(long id, long version, String note) {
    String action = note == null ? "REQUEST_WITHDRAW" : "REQUEST_EDIT";
    User actor = require(action, id);
    var item = ticket(actor, id, true);
    if (item.version() != version) throw new DuplicateResourceException("Phiếu đã thay đổi. Hãy tải lại.");
    if (note == null) {
      requests.withdraw(id);
    } else {
      requests.updateNote(id, note.trim());
    }
    audit.record(actor, item.owner(), id, action, "OK",
        note == null ? "PENDING → CANCELLED" : item.note() + " → " + note.trim());
  }

  @Override
  public List<Map<String, Object>> messages(long id, Long before, Long after) {
    User actor = require("REQUEST_CHAT", id);
    var item = ticket(actor, id, false);
    if (before != null && after != null) throw new IllegalArgumentException("Chỉ chọn một mốc tin nhắn");
    var rows = messages.findPage(id, before, after);
    if (after == null) Collections.reverse(rows);
    if (after == null || !rows.isEmpty()) audit.record(actor, item.owner(), id, "READ_MESSAGES", "OK", null);
    return rows;
  }

  @Override
  public long send(long id, String body) {
    User actor = require("REQUEST_CHAT", id);
    var item = ticket(actor, id, true);
    long key = messages.insert(id, actor.getId(), actor.getFullName(), role(actor), body.trim());
    audit.record(actor, item.owner(), id, "SEND_MESSAGE", "OK", "message=" + key);
    return key;
  }
}
