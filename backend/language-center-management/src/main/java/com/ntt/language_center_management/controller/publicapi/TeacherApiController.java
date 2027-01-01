package com.ntt.language_center_management.controller.publicapi;

import com.ntt.language_center_management.dto.response.ApiResponse;
import com.ntt.language_center_management.dto.response.TeacherOptionResponse;
import com.ntt.language_center_management.service.TeacherService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
public class TeacherApiController {
  private final TeacherService teacherService;

  @GetMapping
  public ApiResponse<List<TeacherOptionResponse>> getActiveTeachers() {
    return new ApiResponse<>(
        200, "Lấy danh sách giảng viên thành công", teacherService.getActiveTeachers());
  }
}
