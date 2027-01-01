package com.ntt.language_center_management.integration.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ntt.language_center_management.dto.request.*;
import com.ntt.language_center_management.mapper.*;
import com.ntt.language_center_management.policy.*;
import com.ntt.language_center_management.repository.*;
import com.ntt.language_center_management.security.CurrentUserResolver;
import com.ntt.language_center_management.service.EnrollmentLifecycle;
import com.ntt.language_center_management.service.impl.EnrollmentServiceImpl;
import com.ntt.language_center_management.validation.EnrollmentValidationPipelines;
import java.util.Optional;

import com.ntt.language_center_management.entity.*;
import com.ntt.language_center_management.enums.*;
import com.ntt.language_center_management.factory.EnrollmentFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.sql.Time;
import java.time.Clock;
import java.util.Date;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

abstract class EnrollmentFixture {
  @PersistenceContext EntityManager entityManager;
  @Autowired EnrollmentRepository enrollments;
  @Autowired NotificationRepository notifications;
  @Autowired CourseClassRepository classes;
  @Autowired StudentRepository students;
  @Autowired DataSource dataSource;
  Student student;
  Course course;
  Courseclass target;
  Enrollment source;

  @BeforeEach
  void fixtures() {
    var role = persist(new Role(null, "STUDENT", "Học viên"));
    var user = new User(null, "student", "test-hash", "Học viên", "student@example.com", AccountStatus.ACTIVE, new Date());
    user.setRoleId(role);
    persist(user);
    student = new Student(null, "S001");
    student.setUserId(user);
    persist(student);
    var language = persist(new Language(null, "EN", "English", CatalogStatus.ACTIVE));
    var level = new Level(null, "A1", "Beginner", 1, CatalogStatus.ACTIVE);
    level.setLanguageId(language);
    persist(level);
    course = new Course();
    course.setCourseCode("EN-A1"); course.setCourseName("English A1"); course.setSlug("en-a1");
    course.setTuitionFee(BigDecimal.TEN); course.setTotalSessions(10);
    course.setStatus(CatalogStatus.ACTIVE); course.setCreatedAt(new Date()); course.setLevelId(level);
    persist(course);
    source = enrollment(scheduledClass("SOURCE"), EnrollmentStatus.CONFIRMED);
    target = scheduledClass("TARGET");
    entityManager.flush();
  }

  EnrollmentServiceImpl registrationService() {
    return registrationService(Clock.fixed(java.time.Instant.parse("2026-09-01T00:00:00Z"), java.time.ZoneOffset.UTC));
  }

  EnrollmentServiceImpl registrationService(Clock clock) {
    var eligibility = new EnrollmentEligibilityPolicy(enrollments);
    var transfer = new EnrollmentTransferPolicy(clock);
    var users = mock(UserRepository.class);
    when(users.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(student.getUserId()));
    var resolver = new CurrentUserResolver(users, students, mock(TeacherRepository.class));
    return new EnrollmentServiceImpl(enrollments, classes, students, users,
        mock(EnrollmentMapper.class), mock(CourseMapper.class), mock(CourseClassMapper.class),
        mock(ClassScheduleMapper.class), mock(ClassScheduleRepository.class), resolver,
        new EnrollmentAccessPolicy(), eligibility, new EnrollmentCancellationPolicy(clock), transfer,
        new EnrollmentFactory(clock), new EnrollmentLifecycle(clock),
        new EnrollmentValidationPipelines(eligibility, transfer), entityManager);
  }

  Courseclass scheduledClass(String code) {
    var value = new Courseclass();
    value.setClassCode(code); value.setClassName(code); value.setCourseId(course);
    value.setStatus(ClassStatus.OPEN); value.setMaxStudents(20); value.setAppliedTuitionFee(BigDecimal.TEN);
    value.setStartDate(java.sql.Date.valueOf("2026-10-01")); value.setEndDate(java.sql.Date.valueOf("2026-12-31"));
    value.setCreatedAt(new Date()); persist(value);
    var schedule = new Classschedule(null, (short) 2, Time.valueOf("18:00:00"), Time.valueOf("20:00:00"), DeliveryMode.ONLINE);
    schedule.setCourseClassId(value); persist(schedule);
    return value;
  }

  Enrollment enrollment(Courseclass courseClass, EnrollmentStatus status) {
    var enrollment = new EnrollmentFactory(Clock.systemUTC()).createConfirmed(student, courseClass);
    enrollment.setEnrollmentStatus(status);
    return persist(enrollment);
  }

  <T> T persist(T value) { entityManager.persist(value); return value; }
}
