package com.ntt.language_center_management;

import com.ntt.language_center_management.repository.*;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@TestConfiguration
@EnableTransactionManagement
@Import({AccountPermissionRepository.class, BusinessAuditRepository.class, RequestMessageRepository.class,
    ServiceRequestRepository.class, TransferNotificationRepository.class})
public class AccessJpaConfig {
  @Bean
  static PersistenceExceptionTranslationPostProcessor exceptionTranslation() {
    return new PersistenceExceptionTranslationPostProcessor();
  }
}
