package com.ntt.language_center_management.controller.admin;

import com.ntt.language_center_management.dto.response.ApiResponse;
import com.ntt.language_center_management.repository.CourseRepository;
import com.ntt.language_center_management.repository.TeacherRepository;
import com.ntt.language_center_management.service.impl.CourseChatStore;
import java.util.Set;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/courses/{courseId}/chat-teacher")
public class AdminChatTeacherController {
  private final CourseRepository courses;
  private final TeacherRepository teachers;
  private final CourseChatStore store;

  public AdminChatTeacherController(CourseRepository courses, TeacherRepository teachers, CourseChatStore store) {
    this.courses = courses;
    this.teachers = teachers;
    this.store = store;
  }

  public record Assignment(Integer teacherId) {}

  @GetMapping
  public ApiResponse<Assignment> current(@PathVariable Integer courseId) {
    return new ApiResponse<>(200, "OK", new Assignment(store.assignments(courseId).get(courseId)));
  }

  @PutMapping
  public ApiResponse<Assignment> update(@PathVariable Integer courseId, @RequestBody Assignment request) {
    if (request.teacherId() != null) {
      if (courses.publishedFreeCourses(Set.of(courseId)).isEmpty()) {
        throw new IllegalArgumentException("Chỉ phân công cho khóa miễn phí đang hoạt động và đã xuất bản");
      }
      if (teachers.activeChatContacts(Set.of(request.teacherId())).isEmpty()) {
        throw new IllegalArgumentException("Giảng viên không còn hoạt động");
      }
    }
    store.assign(courseId, request.teacherId());
    return new ApiResponse<>(200, "Đã lưu giảng viên hỗ trợ", request);
  }
}
