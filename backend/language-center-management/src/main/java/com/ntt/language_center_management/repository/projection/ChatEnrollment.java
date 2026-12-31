package com.ntt.language_center_management.repository.projection;

public record ChatEnrollment(Integer enrollmentId, Integer classId, String className,
                             Integer studentId, String studentName, Integer teacherId, String teacherName,
                             Integer courseId, String courseName) {
  public String roomKey() {
    if (enrollmentId == null) return "free-" + courseId + "-" + studentId + "-" + teacherId;
    return classId + "-" + enrollmentId + "-" + studentId + "-" + teacherId;
  }
}
