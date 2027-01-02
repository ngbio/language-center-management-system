package com.ntt.language_center_management.integration.service;

import com.ntt.language_center_management.dto.response.TransferOption;
import com.ntt.language_center_management.repository.BusinessAuditRepository;
import com.ntt.language_center_management.repository.RequestMessageRepository;
import com.ntt.language_center_management.repository.ServiceRequestRepository;
import com.ntt.language_center_management.repository.TransferNotificationRepository;
import com.ntt.language_center_management.service.PermissionService;
import com.ntt.language_center_management.service.TransferRequestService;
import com.ntt.language_center_management.service.impl.AuditServiceImpl;
import com.ntt.language_center_management.service.impl.TransferMaintenanceScheduler;
import com.ntt.language_center_management.service.impl.TransferRequestServiceImpl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ntt.language_center_management.entity.*;
import com.ntt.language_center_management.enums.*;
import com.ntt.language_center_management.exception.*;
import com.ntt.language_center_management.factory.EnrollmentFactory;
import com.ntt.language_center_management.policy.*;
import com.ntt.language_center_management.validation.EnrollmentValidationPipelines;
import java.math.BigDecimal;
import java.time.*;
import java.util.Date;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@SpringJUnitConfig(TransferWorkflowTest.Config.class)
@Transactional
class TransferWorkflowTest extends EnrollmentFixture {
  @org.springframework.context.annotation.Configuration
  @org.springframework.context.annotation.Import(com.ntt.language_center_management.AccessJpaConfig.class)
  static class Config extends EnrollmentTransferQueryTest.Config {}

  @Autowired PlatformTransactionManager transactions;
  @Autowired BusinessAuditRepository audits;
  @Autowired ServiceRequestRepository requests;
  @Autowired RequestMessageRepository messages;
  @Autowired TransferNotificationRepository notifications;
  JdbcTemplate db;
  TransferRequestService desk;
  TransferMaintenanceScheduler maintenance;
  User owner, admin, consultant;
  int eid, from, to;
  final ThreadLocal<User> actor = new ThreadLocal<>();
  final Clock clock = mock(Clock.class);
  final Instant start = Instant.parse("2026-10-01T11:00:00Z"); // 18:00 in Vietnam

  @BeforeEach
  void setup() {
    when(clock.getZone()).thenReturn(ZoneId.of("Asia/Ho_Chi_Minh"));
    when(clock.instant()).thenReturn(start.minusSeconds(86400));
    db = new JdbcTemplate(dataSource);
    var access = mock(PermissionService.class);
    when(access.actor()).thenAnswer(call -> actor.get());
    var policy = new EnrollmentTransferPolicy(clock);
    desk = new TransferRequestServiceImpl(requests,
        messages, access, new AuditServiceImpl(audits), enrollments, classes, policy,
        new EnrollmentValidationPipelines(new EnrollmentEligibilityPolicy(enrollments), policy),
        registrationService(clock));
    maintenance = new TransferMaintenanceScheduler(requests,
        notifications, desk, clock);
    owner = student.getUserId();
    actor.set(owner);
    admin = user("admin", persist(new Role(null, "ADMIN", "Admin")));
    consultant = user("staff", persist(new Role(null, "CONSULTANT", "Staff")));
    source.setPaymentStatus(EnrollmentPaymentStatus.PAID);
    source.getCourseClassId().setStatus(ClassStatus.FULL);
    target.setAppliedTuitionFee(BigDecimal.valueOf(500));
    target.setMaxStudents(1);
    eid = source.getId();
    from = source.getCourseClassId().getId();
    to = target.getId();
    entityManager.flush();
  }

  @AfterEach void clearActor() { actor.remove(); }

  private User user(String name, Role role) {
    var value = new User(null, name, "test-hash", name, name + "@example.org", AccountStatus.ACTIVE, new Date());
    value.setRoleId(role);
    return persist(value);
  }

  private long request() {
    actor.set(owner);
    return desk.create(eid, to, "Đổi giờ");
  }

  private void approve(long id) {
    actor.set(admin);
    desk.decide(id, 0, "APPROVE", null);
  }

  private int count(String table) {
    return db.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
  }

  @Test void CL01_ownerAndValidTargetOnly() {
    assertThat(desk.options(eid)).extracting(TransferOption::id).containsExactly(to);
    assertThat(desk.options(eid).getFirst().schedule()).hasSize(1);
    assertThatThrownBy(() -> desk.create(eid, from, "")).isInstanceOf(IllegalArgumentException.class);
    target.setCourseId(new Course(987));
    assertThatThrownBy(this::request).hasMessageContaining("cùng khóa");
    target.setCourseId(course);
    actor.set(user("other", owner.getRoleId()));
    assertThatThrownBy(() -> desk.create(eid, to, "")).isInstanceOf(ResourceNotFoundException.class);
    assertThat(count("service_requests")).isZero();
  }

  @Test void CL02_legacyWithdrawAndRejectionNeverMoveEnrollment() {
    long old = request();
    db.update("UPDATE service_requests SET target_class_id=NULL WHERE id=?", old);
    entityManager.clear();
    assertThatThrownBy(() -> approve(old)).hasMessageContaining("thiếu lớp đích");
    actor.set(owner);
    desk.change(old, 0, null);
    assertThatThrownBy(() -> approve(old)).isInstanceOf(DuplicateResourceException.class);
    long next = request();
    actor.set(consultant);
    desk.decide(next, 0, "REJECT", "Không phù hợp");
    assertThatThrownBy(() -> approve(next)).isInstanceOf(DuplicateResourceException.class);
    assertThat(source.getCourseClassId().getId()).isEqualTo(from);
  }

  @Test void CL04_bothStartBoundariesAndExpiry() {
    entityManager.clear();
    source = enrollments.findById(eid).orElseThrow();
    target = classes.findById(to).orElseThrow();
    for (var value : List.of(source.getCourseClassId(), target)) {
      value.getClassscheduleList().getFirst().setDayOfWeek((short) 4);
    }
    when(clock.instant()).thenReturn(start.minusSeconds(1));
    long id = request();
    when(clock.instant()).thenReturn(start);
    assertThatThrownBy(() -> approve(id)).hasMessageContaining("khai giảng");
    source.getCourseClassId().setStartDate(java.sql.Date.valueOf("2026-10-02"));
    entityManager.flush();
    assertThatThrownBy(() -> approve(id)).hasMessageContaining("khai giảng");
    maintenance.expireRequests();
    assertThat(desk.list(id, null).getFirst().get("status")).isEqualTo("EXPIRED");
    assertThat(source.getCourseClassId().getId()).isEqualTo(from);
    maintenance.deliverNotifications();
    assertThat(count("notification")).isOne();
  }

  @Test void CL05_fullOrConflictingTargetFailsAtSubmissionAndApproval() {
    target.setStatus(ClassStatus.FULL);
    assertThatThrownBy(this::request).isInstanceOf(IllegalArgumentException.class);
    target.setStatus(ClassStatus.OPEN);
    long id = request();
    target.setStatus(ClassStatus.FULL);
    assertThatThrownBy(() -> approve(id)).isInstanceOf(IllegalArgumentException.class);
    target.setStatus(ClassStatus.OPEN);
    enrollment(scheduledClass("OTHER"), EnrollmentStatus.CONFIRMED);
    entityManager.flush();
    assertThatThrownBy(() -> approve(id)).hasMessageContaining("trùng thời gian");
    assertThat(source.getCourseClassId().getId()).isEqualTo(from);
  }

  @Test void CL06_paidAndConfirmedRequiredIncludingAtApproval() {
    source.setPaymentStatus(EnrollmentPaymentStatus.PENDING);
    assertThatThrownBy(this::request).isInstanceOf(IllegalArgumentException.class);
    source.setPaymentStatus(EnrollmentPaymentStatus.PAID);
    long id = request();
    var pending = new Payment(null, "WAIT", PaymentMethod.MOMO, BigDecimal.TEN, PaymentTransactionStatus.PENDING, new Date());
    pending.setEnrollmentId(source);
    persist(pending);
    entityManager.flush();
    assertThat(db.queryForObject("SELECT COUNT(*) FROM payment WHERE enrollment_id=? AND status='PENDING'", Integer.class, eid)).isOne();
    assertThatThrownBy(() -> approve(id)).hasMessageContaining("Đang chờ");
    pending.setStatus(PaymentTransactionStatus.FAILED);
    source.setPaymentStatus(EnrollmentPaymentStatus.REFUNDED);
    entityManager.flush();
    assertThatThrownBy(() -> approve(id)).hasMessageContaining("thanh toán");
    maintenance.expireRequests();
    assertThat(desk.list(id, null).getFirst().get("status")).isEqualTo("EXPIRED");
  }

  @Test void CL07_CL10_sameIdPaymentHistoryScheduleSeatsAndDecision() {
    var payment = new Payment(null, "ORIGINAL", PaymentMethod.MOMO, BigDecimal.TEN, PaymentTransactionStatus.PAID, new Date());
    payment.setEnrollmentId(source);
    persist(payment);
    entityManager.flush();
    long id = request();
    approve(id);
    entityManager.flush();
    entityManager.clear();
    var updated = enrollments.findById(eid).orElseThrow();
    assertThat(updated.getPaymentStatus()).isEqualTo(EnrollmentPaymentStatus.PAID);
    assertThat(updated.getAmountDue()).isEqualByComparingTo(BigDecimal.TEN);
    assertThat(updated.getCourseClassId().getId()).isEqualTo(to);
    assertThat(updated.getCourseClassId().getClassscheduleList().getFirst().getCourseClassId().getId()).isEqualTo(to);
    assertThat(classes.findById(from).orElseThrow().getStatus()).isEqualTo(ClassStatus.OPEN);
    assertThat(updated.getCourseClassId().getStatus()).isEqualTo(ClassStatus.FULL);
    assertThat(count("payment")).isOne();
    var original = entityManager.find(Payment.class, payment.getId());
    assertThat(original.getEnrollmentId().getId()).isEqualTo(eid);
    assertThat(original.getAmount()).isEqualByComparingTo(BigDecimal.TEN);
    assertThat(original.getStatus()).isEqualTo(PaymentTransactionStatus.PAID);
    assertThat(original.getTransactionCode()).isEqualTo("ORIGINAL");
    var ticket = entityManager.find(ServiceRequest.class, id);
    assertThat(ticket.getDecidedBy()).isEqualTo(admin.getId());
    assertThat(ticket.getDecidedAt()).isNotNull();
    assertThat(ticket.getStatus()).isEqualTo("COMPLETED");
    assertThat(ticket.getOpenEnrollmentId()).isNull();
  }

  @Test void CL08_oneOpenAndRepeatedTransfers() {
    var third = scheduledClass("THIRD");
    long first = request();
    assertThat(request()).isEqualTo(first);
    assertThatThrownBy(() -> desk.create(eid, third.getId(), "")).isInstanceOf(DuplicateResourceException.class);
    approve(first);
    actor.set(owner);
    long second = desk.create(eid, third.getId(), "");
    approve(second);
    assertThat(entityManager.find(ServiceRequest.class, second).getSourceClassId()).isEqualTo(to);
    assertThat(source.getCourseClassId().getId()).isEqualTo(third.getId());
    assertThat(count("service_requests")).isEqualTo(2);
  }

  private TransactionTemplate commitFixtures() {
    TestTransaction.flagForCommit();
    TestTransaction.end();
    var tx = new TransactionTemplate(transactions);
    tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    return tx;
  }

  @Test @DirtiesContext
  void CL09_rollbackThenRetryOnlyTheNotice() {
    long id = request();
    var tx = commitFixtures();
    db.execute("ALTER TABLE business_audit ADD CONSTRAINT reject_audit CHECK(action_code <> 'TRANSFER_DECIDE')");
    assertThatThrownBy(() -> tx.executeWithoutResult(status -> approve(id)))
        .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    assertThat(db.queryForObject("SELECT course_class_id FROM enrollment WHERE id=?", Integer.class, eid)).isEqualTo(from);
    assertThat(db.queryForObject("SELECT status FROM service_requests WHERE id=?", String.class, id)).isEqualTo("PENDING");
    assertThat(db.queryForObject("SELECT status FROM courseclass WHERE id=?", String.class, to)).isEqualTo("OPEN");
    maintenance.deliverNotifications();
    assertThat(count("notification")).isZero();
    db.execute("ALTER TABLE business_audit DROP CONSTRAINT reject_audit");
    db.execute("ALTER TABLE notification ADD CONSTRAINT reject_notice CHECK(user_id < 0)");
    tx.executeWithoutResult(status -> approve(id));
    maintenance.deliverNotifications();
    assertThat(count("notification")).isZero();
    assertThat(db.queryForObject("SELECT status FROM service_requests WHERE id=?", String.class, id)).isEqualTo("COMPLETED");
    db.execute("ALTER TABLE notification DROP CONSTRAINT reject_notice");
    maintenance.deliverNotifications();
    maintenance.deliverNotifications();
    assertThat(count("notification")).isOne();
    assertThat(count("business_audit")).isEqualTo(2);
  }

  @Test @DirtiesContext
  void CL03_twoReviewersOneDecision() throws Exception {
    long id = request();
    race(id, id);
  }

  @Test @DirtiesContext
  void CL05_twoStudentsOneRemainingSeat() throws Exception {
    long first = request();
    var secondOwner = user("second", owner.getRoleId());
    var other = new Student(null, "S002");
    other.setUserId(secondOwner);
    persist(other);
    var another = new EnrollmentFactory(clock).createConfirmed(other, scheduledClass("SECOND"));
    another.setPaymentStatus(EnrollmentPaymentStatus.PAID);
    persist(another);
    entityManager.flush();
    actor.set(secondOwner);
    race(first, desk.create(another.getId(), to, ""));
  }

  private void race(long first, long second) throws Exception {
    var tx = commitFixtures();
    var gate = new CyclicBarrier(2);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var left = pool.submit(() -> review(tx, gate, first, admin));
      var right = pool.submit(() -> review(tx, gate, second, consultant));
      var results = List.of(left.get(15, TimeUnit.SECONDS), right.get(15, TimeUnit.SECONDS));
      assertThat(results).containsOnlyOnce(0);
      int winner = results.get(0) + results.get(1);
      assertThat(db.queryForObject("SELECT decided_by FROM service_requests WHERE status='COMPLETED'", Integer.class))
          .isEqualTo(winner);
      assertThat(db.queryForObject("SELECT actor_id FROM business_audit WHERE action_code='TRANSFER_DECIDE'", Integer.class))
          .isEqualTo(winner);
      assertThat(db.queryForObject("SELECT COUNT(*) FROM enrollment WHERE course_class_id=?", Integer.class, to)).isOne();
    }
  }

  private int review(TransactionTemplate tx, CyclicBarrier gate, long id, User reviewer) throws Exception {
    actor.set(reviewer);
    try {
      gate.await(10, TimeUnit.SECONDS);
      tx.executeWithoutResult(status -> desk.decide(id, 0, "APPROVE", null));
      return reviewer.getId();
    } catch (DuplicateResourceException | IllegalArgumentException unavailable) {
      return 0;
    } finally {
      actor.remove();
    }
  }
}
