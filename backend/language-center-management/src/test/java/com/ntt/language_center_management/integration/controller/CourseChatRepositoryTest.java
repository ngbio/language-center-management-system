package com.ntt.language_center_management.integration.controller;

import static org.junit.jupiter.api.Assertions.assertTrue;
import com.ntt.language_center_management.repository.EnrollmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.auto_quote_keyword=true")
class CourseChatRepositoryTest {
  @Autowired EnrollmentRepository enrollments;
  @Autowired com.ntt.language_center_management.repository.CourseClassRepository classes;

  @Test
  void validatesBothChatQueryModes() {
    assertTrue(classes.freeChatTeachers(null, null).isEmpty());
    assertTrue(classes.freeChatTeachers(1, 4).isEmpty());
    assertTrue(enrollments.findChatEnrollments(null, null, 3, false).isEmpty());
    assertTrue(enrollments.findChatEnrollments(1, null, 3, false).isEmpty());
    assertTrue(enrollments.findChatEnrollments(1, 8, 4, true).isEmpty());
  }
}
