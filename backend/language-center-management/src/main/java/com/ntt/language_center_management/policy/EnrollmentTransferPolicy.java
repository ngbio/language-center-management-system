package com.ntt.language_center_management.policy;

import com.ntt.language_center_management.entity.Courseclass;
import com.ntt.language_center_management.entity.Enrollment;
import com.ntt.language_center_management.enums.ClassStatus;
import com.ntt.language_center_management.enums.EnrollmentPaymentStatus;
import com.ntt.language_center_management.enums.EnrollmentStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import com.ntt.language_center_management.util.ApplicationDateTimeUtils;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EnrollmentTransferPolicy {
  private final Clock clock;

  public void validateSource(Enrollment enrollment) {
    if (enrollment.getEnrollmentStatus() != EnrollmentStatus.CONFIRMED
        || enrollment.getPaymentStatus() != EnrollmentPaymentStatus.PAID) {
      throw new IllegalArgumentException(
          "Chỉ được chuyển lớp cho đăng ký đã xác nhận và đã thanh toán");
    }
    validateSourceClass(enrollment.getCourseClassId());
  }

  public void validateDifferentClass(Integer sourceId, Integer targetId) {
    if (sourceId.equals(targetId)) throw new IllegalArgumentException("Lớp chuyển đến phải khác lớp hiện tại");
  }

  public void validateSameCourse(Courseclass source, Courseclass target) {
    if (!source.getCourseId().getId().equals(target.getCourseId().getId())) {
      throw new IllegalArgumentException("Chỉ được chuyển sang lớp thuộc cùng khóa học");
    }
  }

  private void validateSourceClass(Courseclass sourceClass) {
    if (!Set.of(ClassStatus.OPEN, ClassStatus.FULL).contains(sourceClass.getStatus())) {
      throw new IllegalArgumentException("Không thể chuyển khi lớp hiện tại đã bắt đầu hoặc kết thúc");
    }
    validateStart(sourceClass);
  }

  public void validateStart(Courseclass course) {
    var date = ApplicationDateTimeUtils.toLocalDate(course.getStartDate(), clock.getZone());
    if (date != null && date.isAfter(LocalDate.now(clock))) return;
    if (date != null && date.equals(LocalDate.now(clock)) && course.getClassscheduleList() != null) {
      // start_date is DATE. Without a matching slot the cutoff is midnight.
      var first = course.getClassscheduleList().stream()
          .filter(slot -> slot.getDayOfWeek() == date.getDayOfWeek().getValue())
          .map(slot -> ApplicationDateTimeUtils.toLocalTime(slot.getStartTime(), clock.getZone()))
          .min(LocalTime::compareTo).orElse(LocalTime.MIDNIGHT);
      if (clock.instant().isBefore(date.atTime(first).atZone(clock.getZone()).toInstant())) return;
    }
    throw new IllegalArgumentException("Đã đến thời điểm khai giảng, không thể chuyển lớp");
  }
}
