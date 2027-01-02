package com.ntt.language_center_management.integration;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ntt.language_center_management.repository.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
    "spring.test.database.replace=none",
    "spring.datasource.url=jdbc:h2:mem:locktest;MODE=MySQL;NON_KEYWORDS=USER;DB_CLOSE_DELAY=-1",
    "spring.jpa.database-platform=com.ntt.language_center_management.config.TiDbCompatibleMySQLDialect",
    "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=create"
})
@Import({RowLockSqlTest.SqlCapture.class, ServiceRequestRepository.class})
class RowLockSqlTest {
  @TestConfiguration
  static class SqlCapture {
    final List<String> statements = new ArrayList<>();

    @Bean
    HibernatePropertiesCustomizer captureSql() {
      return properties -> properties.put("hibernate.session_factory.statement_inspector",
          (StatementInspector) sql -> {
            statements.add(sql.toLowerCase(Locale.ROOT).strip());
            return sql;
          });
    }
  }

  @Autowired SqlCapture capture;
  @Autowired ServiceRequestRepository requests;
  @Autowired EnrollmentRepository enrollments;
  @Autowired CourseClassRepository classes;
  @Autowired ClassScheduleRepository schedules;
  @Autowired LessonRepository lessons;
  @Autowired QuizRepository quizzes;
  @Autowired QuizAttemptRepository attempts;
  @Autowired PasswordResetTokenRepository tokens;

  @Test
  void everyWriteLockKeepsForUpdateWithoutAliasTargets() {
    checkLock(() -> requests.findById(1L, true));
    checkLock(() -> enrollments.lockById(1));
    checkLock(() -> classes.lockById(1));
    checkLock(() -> schedules.lockById(1));
    checkLock(() -> lessons.lockById(1));
    checkLock(() -> quizzes.lockById(1L));
    checkLock(() -> attempts.lockById(1L));
    checkLock(() -> tokens.lockByTokenHash("missing"));
  }

  private void checkLock(Runnable query) {
    capture.statements.clear();
    query.run();
    assertTrue(capture.statements.stream().anyMatch(sql -> sql.endsWith(" for update")),
        () -> "Expected a plain FOR UPDATE clause: " + capture.statements);
  }
}
