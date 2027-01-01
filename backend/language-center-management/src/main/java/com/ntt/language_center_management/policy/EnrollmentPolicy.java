package com.ntt.language_center_management.policy;

import com.ntt.language_center_management.enums.EnrollmentStatus;
import java.util.Set;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EnrollmentPolicy {
  public static final Set<EnrollmentStatus> CAPACITY_RESERVED_STATUSES =
      Set.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED);
}
