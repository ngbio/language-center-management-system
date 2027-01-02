package com.ntt.language_center_management.access;

import com.ntt.language_center_management.repository.AccountPermissionRepository;
import com.ntt.language_center_management.repository.BusinessAuditRepository;
import com.ntt.language_center_management.repository.RequestMessageRepository;
import com.ntt.language_center_management.repository.ServiceRequestRepository;
import com.ntt.language_center_management.repository.TransferNotificationRepository;
import com.ntt.language_center_management.service.AuditService;
import com.ntt.language_center_management.service.PermissionService;
import com.ntt.language_center_management.service.TransferRequestService;
import com.ntt.language_center_management.service.impl.AuditServiceImpl;
import com.ntt.language_center_management.service.impl.PermissionServiceImpl;
import com.ntt.language_center_management.service.impl.TransferMaintenanceScheduler;
import com.ntt.language_center_management.service.impl.TransferRequestServiceImpl;

import com.ntt.language_center_management.entity.*;
import com.ntt.language_center_management.enums.*;
import com.ntt.language_center_management.exception.*;
import com.ntt.language_center_management.repository.*;
import java.util.*;
import com.ntt.language_center_management.policy.EnrollmentTransferPolicy;
import com.ntt.language_center_management.validation.EnrollmentValidationPipelines;
import com.ntt.language_center_management.service.EnrollmentService;
import com.ntt.language_center_management.dto.request.TransferEnrollmentRequest;
import org.junit.jupiter.api.*;
import com.ntt.language_center_management.AccessJpaConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(AccountAccessTest.Config.class)
class AccountAccessTest {
  @Configuration
  @Import(AccessJpaConfig.class)
  static class Config {
    @Bean
    DriverManagerDataSource dataSource() {
      return new DriverManagerDataSource(
          "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=USER;DB_CLOSE_DELAY=-1", "sa", "");
    }

    @Bean
    LocalContainerEntityManagerFactoryBean entityManagerFactory(DriverManagerDataSource source) {
      var factory = new LocalContainerEntityManagerFactoryBean();
      factory.setDataSource(source);
      factory.setPackagesToScan("com.ntt.language_center_management.entity");
      factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
      return factory;
    }

    @Bean
    JpaTransactionManager transactionManager(jakarta.persistence.EntityManagerFactory factory) {
      return new JpaTransactionManager(factory);
    }
  }

  @Autowired BusinessAuditRepository audits;
  @Autowired ServiceRequestRepository requests;
  @Autowired RequestMessageRepository messages;
  @Autowired TransferNotificationRepository notifications;
  @Autowired AccountPermissionRepository permissions;

  final UserRepository users = mock(UserRepository.class);
  final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
  @Autowired DriverManagerDataSource source;
  JdbcTemplate db;
  AuditService audit;
  PermissionService access;
  TransferRequestService desk;
  final CourseClassRepository classes = mock(CourseClassRepository.class);
  final EnrollmentService service = mock(EnrollmentService.class);

  User account(int id, String code) {
    Role role = new Role();
    role.setRoleCode(code);
    User user = new User();
    user.setId(id);
    user.setRoleId(role);
    user.setFullName("User " + id);
    when(users.findById(id)).thenReturn(Optional.of(user));
    when(users.findByEmailIgnoreCase("u" + id)).thenReturn(Optional.of(user));
    db.update("INSERT INTO `user` VALUES (?,?)", id, user.getFullName());
    return user;
  }

  void login(int id) {
    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken("u" + id, null, List.of()));
  }

  @BeforeEach
  void prepare() {
    db = new JdbcTemplate(source);
    audit = new AuditServiceImpl(audits);
    access = new PermissionServiceImpl(users, permissions, audit, Optional.empty());
    desk = new TransferRequestServiceImpl(requests,
        messages, access, audit, enrollments, classes,
      new EnrollmentTransferPolicy(java.time.Clock.systemUTC()), mock(EnrollmentValidationPipelines.class), service);

    var migration = new ResourceDatabasePopulator(new FileSystemResource("../../data/migrate_user_permissions_mysql.sql"));
    migration.execute(source);
    migration.execute(source);
    new ResourceDatabasePopulator(new FileSystemResource("../../data/migrate_transfer_requests_mysql.sql")).execute(source);
    db.execute("CREATE TABLE payment(enrollment_id INT,status VARCHAR(20))");
    db.execute("CREATE TABLE refund(enrollment_id INT,status VARCHAR(20))");
    db.execute("CREATE TABLE notification(id INT AUTO_INCREMENT PRIMARY KEY,read_at TIMESTAMP,user_id INT,title VARCHAR(200),content TEXT,notification_type VARCHAR(30),dedup_key VARCHAR(160) UNIQUE,is_read BOOLEAN,created_at TIMESTAMP)");
    when(classes.findById(8)).thenReturn(Optional.of(new Courseclass(8)));
    db.execute("CREATE TABLE `user`(id INT PRIMARY KEY, full_name VARCHAR(150))");
    db.execute("CREATE TABLE courseclass(id INT PRIMARY KEY, class_name VARCHAR(100),class_code VARCHAR(30),start_date DATE)");
    db.update("INSERT INTO courseclass VALUES(7,'N5','N5',NULL),(8,'N5B','N5B',NULL)");
    account(1, "ADMIN");
    account(2, "CONSULTANT");
    account(3, "CONSULTANT");
    var owner = account(4, "STUDENT");
    account(5, "STUDENT");
    account(6, "TEACHER");
    var enrollment = mock(Enrollment.class);
    var student = mock(Student.class);
    var course = mock(Courseclass.class);
    when(enrollments.lockById(9)).thenReturn(Optional.of(enrollment));
    when(enrollment.getStudentId()).thenReturn(student);
    when(student.getUserId()).thenReturn(owner);
    when(enrollment.getCourseClassId()).thenReturn(course);
    when(enrollment.getEnrollmentStatus()).thenReturn(EnrollmentStatus.CONFIRMED);
    when(enrollment.getPaymentStatus()).thenReturn(EnrollmentPaymentStatus.PAID);
    when(course.getStatus()).thenReturn(ClassStatus.OPEN);
    when(course.getStartDate()).thenReturn(new Date(System.currentTimeMillis() + 86400000));
    when(course.getId()).thenReturn(7);
    login(1);
  }

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
    db.execute("DROP ALL OBJECTS");
  }

  @Test
  void hibernateReadsMigratedTablesWrittenByAccessServices() {
    access.update(2, 0, Set.of("REQUEST_VIEW", "REQUEST_CHAT", "REQUEST_EDIT"), "Thử ánh xạ");
    login(4);
    long requestId = desk.create(9, 8, "Đổi giờ");
    login(2);
    desk.change(requestId, 0, "Nội bộ");
    long messageId = desk.send(requestId, "Xin chào");

    var config = new org.hibernate.cfg.Configuration();
    config.getProperties().put("hibernate.connection.datasource", source);
    config.setProperty("hibernate.hbm2ddl.auto", "none");
    config.addAnnotatedClass(AccountPermission.class);
    config.addAnnotatedClass(BusinessAudit.class);
    config.addAnnotatedClass(ServiceRequest.class);
    config.addAnnotatedClass(RequestMessage.class);
    try (var factory = config.buildSessionFactory(); var session = factory.openSession()) {
      var permissions = session.find(AccountPermission.class, 2);
      assertEquals("CONSULTANT", permissions.getRoleCode());
      assertEquals(1L, permissions.getRevision());
      assertEquals(1, permissions.getChangedBy());
      assertNotNull(permissions.getChangedAt());
      assertTrue(permissions.getDenialsCsv().contains("REFUND_CREATE"));
      var message = session.find(RequestMessage.class, messageId);
      assertEquals("Xin chào", message.getBody());
      assertEquals(2, message.getSenderId());
      var ticket = message.getRequest();
      assertEquals(requestId, ticket.getId());
      assertEquals("Nội bộ", ticket.getInternalNote());
      assertEquals(4, ticket.getStudentUserId());
      assertEquals(9, ticket.getOpenEnrollmentId());
      assertEquals("Đổi giờ", ticket.getReason());
      var event = session.createQuery(
          "from BusinessAudit where requestId = :id and actionCode = 'SEND_MESSAGE'", BusinessAudit.class)
          .setParameter("id", requestId).getSingleResult();
      assertEquals(2, event.getActorId());
      assertEquals(4, event.getTargetUserId());
      assertEquals("message=" + messageId, event.getDetail());
      assertNotNull(event.getHappenedAt());
    }
  }

  @Test
  void defaultPermissionsAndImmediateRevocationAcrossSessions() {
    var initial = access.read(2);
    var otherSession = new PermissionServiceImpl(users, permissions, audit, Optional.empty());
    assertTrue(initial.permissions().containsAll(Set.of("REQUEST_CHAT","TRANSFER_DECIDE","REFUND_CREATE")));
    access.update(2, 0, Set.of("REQUEST_VIEW"), "Chỉ xem");
    assertEquals(Set.of(2), access.blockedConsultants());
    assertThrows(DuplicateResourceException.class, () -> access.update(2, 0, Set.of(), "Cũ"));
    login(2);
    for (var session : List.of(access, otherSession)) {
      assertTrue(session.allowed(session.actor(), "REQUEST_VIEW"));
      assertFalse(session.allowed(session.actor(), "REFUND_CREATE"));
      assertThrows(ForbiddenException.class, () -> session.update(2, 1, initial.permissions(), "Tự cấp"));
    }
    login(1);
    assertEquals(initial.permissions(), access.read(3).permissions());
    access.update(2, 1, initial.permissions(), "Khôi phục");
    assertTrue(access.blockedConsultants().isEmpty());
    assertTrue(otherSession.allowed(users.findById(2).orElseThrow(), "REFUND_CREATE"));
    assertEquals(2, audit.list(1, 2, null, "UPDATE_PERMISSIONS", "OK", null, null, null).size());
  }

  @Test
  void stalePermissionWriteCannotOverwriteNewerRevision() {
    var now = java.time.Instant.now();
    permissions.insert(2, "CONSULTANT", "", 1, now);
    assertTrue(permissions.updateIfCurrent(2, "CONSULTANT", "REQUEST_EDIT", 1, now, 1));
    assertFalse(permissions.updateIfCurrent(2, "CONSULTANT", "", 1, now, 1));
    var stored = permissions.findByUserId(2).orElseThrow();
    assertEquals(2L, stored.revision());
    assertEquals("REQUEST_EDIT", stored.denied());
  }

  @Test
  void rejectsInvalidDependenciesAndRoleEscalation() {
    assertThrows(IllegalArgumentException.class, () -> access.update(2, 0, Set.of("REQUEST_CHAT"), "Sai"));
    assertThrows(IllegalArgumentException.class, () -> access.update(4, 0, Set.of("REFUND_VIEW"), "Sai"));
    assertThrows(ForbiddenException.class, () -> access.read(1));
    access.update(6, 0, Set.of("ATTENDANCE_VIEW"), "Chỉ xem");
    login(6);
    assertFalse(access.allowed(access.actor(), "ATTENDANCE_EDIT"));
    assertThrows(ForbiddenException.class, () -> desk.list(null, null));
  }

  @Test
  void pendingRefundAndRevokedDecisionPermissionKeepRequestOpen() {
    login(4);
    long id = desk.create(9, 8, "");
    db.update("INSERT INTO refund VALUES(9,'PENDING')");
    login(2);
    assertThrows(IllegalArgumentException.class, () -> desk.decide(id, 0, "APPROVE", null));
    db.update("UPDATE refund SET status='FAILED'");
    login(1);
    access.update(2, 0, Set.of("REQUEST_VIEW"), "Chỉ xem");
    login(2);
    assertThrows(ForbiddenException.class, () -> desk.decide(id, 0, "APPROVE", null));
    assertEquals("PENDING", desk.list(id, null).getFirst().get("status"));
    verifyNoInteractions(service);
  }

  @Test
  void decisionUsesRequestedClassOnceAndRecordsActor() {
    login(4);
    long id = desk.create(9, 8, "");
    assertThrows(ForbiddenException.class, () -> desk.decide(id, 0, "APPROVE", null));
    login(2);
    desk.decide(id, 0, "APPROVE", null);
    verify(service).transfer(9, new TransferEnrollmentRequest(8));
    assertThrows(DuplicateResourceException.class, () -> desk.decide(id, 0, "APPROVE", null));
    assertEquals(2, db.queryForObject("SELECT decided_by FROM service_requests", Integer.class));
    assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM notification", Integer.class));
    var delivery = new TransferMaintenanceScheduler(requests,
        notifications, desk, java.time.Clock.systemUTC());
    delivery.deliverNotifications();
    delivery.deliverNotifications();
    assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM notification", Integer.class));
    login(4);
    long next = desk.create(9, 8, "");
    login(1);
    assertThrows(IllegalArgumentException.class, () -> desk.decide(next, 0, "REJECT", ""));
    desk.decide(next, 0, "REJECT", "Hết chỗ");
    assertEquals("REJECTED", desk.list(next, null).get(0).get("status"));
    verifyNoMoreInteractions(service);
  }

  @Test
  void ownerOnlyMessagesNotesAndWithdrawal() {
    login(4);
    long id = desk.create(9, 8, "Đổi giờ");
    assertEquals(id, desk.create(9, 8, "Đổi giờ"));
    login(2);
    desk.change(id, 0, "Nội bộ");
    assertThrows(DuplicateResourceException.class, () -> desk.change(id, 0, "Bản cũ"));
    login(3);
    assertEquals("Nội bộ", desk.list(id, null).get(0).get("internal_note"));
    desk.send(id, "Nội dung riêng");
    login(5);
    assertTrue(desk.list(null, null).isEmpty());
    assertThrows(ResourceNotFoundException.class, () -> desk.messages(id, null, null));
    assertThrows(ResourceNotFoundException.class, () -> desk.change(id, 1, null));
    login(4);
    assertFalse(desk.list(id, null).get(0).containsKey("internal_note"));
    assertEquals(1, desk.messages(id, null, null).size());
    assertFalse(audit.list(3, 4, id, "SEND_MESSAGE", "OK", null, null, null).toString().contains("Nội dung riêng"));
    desk.change(id, 1, null);
    assertThrows(DuplicateResourceException.class, () -> desk.send(id, "Đã đóng"));
    assertNotEquals(id, desk.create(9, 8, ""));
  }

  @Test
  void chatPermissionCanBeRevokedWhileOpen() {
    login(4);
    long id = desk.create(9, 8, "");
    login(1);
    access.update(2, 0, Set.of("REQUEST_VIEW", "REQUEST_CHAT"), "Chat");
    login(2);
    desk.send(id, "Chào");
    assertThrows(ForbiddenException.class, () -> desk.change(id, 0, "Không được sửa"));
    login(1);
    access.update(2, 1, Set.of("REQUEST_VIEW"), "Thu hồi");
    login(2);
    assertThrows(ForbiddenException.class, () -> desk.messages(id, null, null));
    assertThrows(ForbiddenException.class, () -> desk.send(id, "Test"));
  }

  @Test
  void legacyEndpointsAreMappedByMethodAndRole() {
    assertEquals("REFUND_CREATE", LegacyPermissions.permission("/api/staff/enrollments/{id}/refunds","POST",true));
    assertEquals("ENROLLMENT_TRANSFER", LegacyPermissions.permission("/api/staff/enrollments/{id}/transfer","POST",true));
    assertEquals("ATTENDANCE_EDIT", LegacyPermissions.permission("/api/lessons/{lessonId}/attendance","PUT",false));
    assertNull(LegacyPermissions.permission("/api/students/me/attendance","GET",false));
    assertEquals("COURSE_CHAT", LegacyPermissions.permission("/api/chat/courses","GET",false));
  }
}
