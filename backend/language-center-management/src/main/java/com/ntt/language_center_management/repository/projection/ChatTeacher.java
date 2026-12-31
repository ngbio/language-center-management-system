package com.ntt.language_center_management.repository.projection;

public record ChatTeacher(Integer courseId, String courseName, Integer teacherId, String teacherName) {
  public ChatEnrollment conversation(Integer studentId, String studentName) {
    return new ChatEnrollment(null, null, "Khóa miễn phí", studentId, studentName, teacherId,
        teacherName, courseId, courseName);
  }
}
