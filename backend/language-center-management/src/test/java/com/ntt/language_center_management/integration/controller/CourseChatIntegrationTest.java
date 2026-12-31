package com.ntt.language_center_management.integration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.ntt.language_center_management.config.SecurityConfig;
import com.ntt.language_center_management.controller.chat.CourseChatController;
import com.ntt.language_center_management.controller.admin.AdminChatTeacherController;
import com.ntt.language_center_management.repository.CourseRepository;
import com.ntt.language_center_management.repository.TeacherRepository;
import com.ntt.language_center_management.dto.response.UserResponse;
import com.ntt.language_center_management.enums.AccountStatus;
import com.ntt.language_center_management.repository.EnrollmentRepository;
import com.ntt.language_center_management.repository.CourseClassRepository;
import com.ntt.language_center_management.repository.UserRepository;
import com.ntt.language_center_management.repository.projection.ChatTeacher;
import com.ntt.language_center_management.repository.projection.ChatEnrollment;
import com.ntt.language_center_management.service.SystemLogService;
import com.ntt.language_center_management.service.UserService;
import com.ntt.language_center_management.service.impl.CourseChatStore;
import com.ntt.language_center_management.util.JwtUtils;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({CourseChatController.class, AdminChatTeacherController.class})
@Import(SecurityConfig.class)
class CourseChatIntegrationTest {
  @Autowired MockMvc mvc;
  @MockitoBean EnrollmentRepository repo;
  @MockitoBean CourseClassRepository classes;
  @MockitoBean CourseRepository courses;
  @MockitoBean TeacherRepository teachers;
  @MockitoBean UserRepository accounts;
  @MockitoBean CourseChatStore store;
  @MockitoBean UserService users;
  @MockitoBean JwtUtils jwt;
  @MockitoBean SystemLogService logs;

  private final ChatEnrollment room = new ChatEnrollment(8, 9, "N5", 3, "Lan", 4, "An", 1, "Japanese");
  private final String url = "/api/chat/courses/1/8/9-8-3-4/messages";

  private void login(int id, String role) {
    when(users.getCurrentUserProfile(any())).thenReturn(new UserResponse(
        id, null, null, null, null, null, null, role, AccountStatus.ACTIVE, null, null));
  }

  @Test @WithMockUser(roles = "STUDENT")
  void studentCanOnlyUseOwnCurrentRoom() throws Exception {
    login(3, "STUDENT");
    when(repo.findChatEnrollments(1, null, 3, false)).thenReturn(List.of(room));
    when(repo.findChatEnrollments(1, 8, 3, false)).thenReturn(List.of(room));
    mvc.perform(get("/api/chat/courses/1")).andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].partnerName").value("An"));
    mvc.perform(get(url.replace("9-8-3-4", "9-8-3-5"))).andExpect(status().isForbidden());
    mvc.perform(get(url.replace("/1/", "/2/"))).andExpect(status().isForbidden());
    mvc.perform(post(url).contentType("application/json").content("{\"text\":\"   \"}"))
        .andExpect(status().isBadRequest());
    verify(store).inbox(3);
    verify(store).assignments(1);
    verifyNoMoreInteractions(store);
    mvc.perform(post(url).contentType("application/json").content("{\"text\":\"  hello \"}"))
        .andExpect(status().isOk());
    verify(store).send(room, "STUDENT", "hello");
  }

  @Test @WithMockUser(roles = "TEACHER")
  void teacherLosesAccessAfterReassignment() throws Exception {
    login(4, "TEACHER");
    when(repo.findChatEnrollments(1, 8, 4, true)).thenReturn(List.of(room)).thenReturn(List.of());
    mvc.perform(get(url)).andExpect(status().isOk());
    mvc.perform(post(url).contentType("application/json").content("{\"text\":\"hello\"}"))
        .andExpect(status().isForbidden());
    verify(store).messages(room.roomKey(), null);
    verifyNoMoreInteractions(store);
  }

  @Test @WithMockUser(roles = "CONSULTANT")
  void staffCannotReadCourseMessages() throws Exception {
    mvc.perform(get(url)).andExpect(status().isForbidden());
    verifyNoInteractions(store);
  }

  @Test @WithMockUser(roles = "STUDENT")
  void freeCourseNeedsNoEnrollmentButRequiresOwnIdentityAndCurrentAssignment() throws Exception {
    login(3, "STUDENT");
    var assigned = new ChatTeacher(7, "Kana", 4, "An");
    when(classes.freeChatTeachers(7, null)).thenReturn(List.of(assigned));
    String base = "/api/chat/courses/7/free/free-7-3-4/messages";
    mvc.perform(get("/api/chat/courses/7")).andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].roomKey").value("free-7-3-4"));
    mvc.perform(post(base).contentType("application/json").content("{\"text\":\"hello\"}"))
        .andExpect(status().isOk());
    verify(store).send(assigned.conversation(3, null), "STUDENT", "hello");
    mvc.perform(get(base.replace("-3-", "-8-"))).andExpect(status().isForbidden());
    mvc.perform(get(base.replace("-4/", "-9/"))).andExpect(status().isForbidden());
    mvc.perform(get(base.replace("/7/", "/5/"))).andExpect(status().isForbidden());
    when(classes.freeChatTeachers(7, null)).thenReturn(List.of());
    mvc.perform(get(base)).andExpect(status().isForbidden());
  }

  @Test @WithMockUser(roles = "TEACHER")
  void teacherCanReplyOnlyToStudentWhoStartedChat() throws Exception {
    login(4, "TEACHER");
    var assigned = new ChatTeacher(7, "Kana", 4, "An");
    when(classes.freeChatTeachers(null, 4)).thenReturn(List.of(assigned));
    when(classes.freeChatTeachers(7, 4)).thenReturn(List.of(assigned));
    var student = mock(UserRepository.ChatStudent.class);
    when(student.getId()).thenReturn(3);
    when(student.getFullName()).thenReturn("Lan");
    when(accounts.activeChatStudents(java.util.Set.of(3))).thenReturn(List.of(student));
    String key = "free-7-3-4";
    String path = "/api/chat/courses/7/free/" + key;
    mvc.perform(get(path + "/messages")).andExpect(status().isForbidden());
    when(store.hasThread(4, key)).thenReturn(true);
    when(store.inbox(4)).thenReturn(java.util.Map.of(key, new CourseChatStore.Summary(7, 3, 100, true)));
    mvc.perform(get("/api/chat/courses")).andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].unread").value(true))
        .andExpect(jsonPath("$.data[0].partnerName").value("Lan"));
    mvc.perform(post(path + "/read/abcdefghijklmnopqrst")).andExpect(status().isOk());
    verify(store).markRead(4, key, "abcdefghijklmnopqrst");
    mvc.perform(post(path + "/messages").contentType("application/json").content("{\"text\":\"reply\"}"))
        .andExpect(status().isOk());
    verify(store).send(assigned.conversation(3, null), "TEACHER", "reply");
  }

  private void directAssignment() {
    var contact = mock(TeacherRepository.ChatContact.class);
    when(contact.getId()).thenReturn(18);
    when(contact.getUserId()).thenReturn(4);
    when(contact.getFullName()).thenReturn("An");
    var course = mock(CourseRepository.FreeCourse.class);
    when(course.getId()).thenReturn(7);
    when(course.getCourseName()).thenReturn("Kana");
    when(courses.publishedFreeCourses(java.util.Set.of(7))).thenReturn(List.of(course));
    when(teachers.activeChatContacts(java.util.Set.of(18))).thenReturn(List.of(contact));
    when(store.assignments(7)).thenReturn(java.util.Map.of(7, 18));
  }

  @Test @WithMockUser(roles = "STUDENT")
  void directAssignmentWorksWithoutClassAndCannotBeChangedByStudent() throws Exception {
    login(3, "STUDENT");
    directAssignment();
    mvc.perform(get("/api/chat/courses/7")).andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].roomKey").value("free-7-3-4"));
    mvc.perform(get("/api/chat/courses/7/free/free-7-3-4/messages")).andExpect(status().isOk());
    mvc.perform(put("/api/admin/courses/7/chat-teacher").contentType("application/json")
        .content("{\"teacherId\":18}")).andExpect(status().isForbidden());
  }

  @Test @WithMockUser(roles = "ADMIN")
  void adminCanOnlyAssignAnActiveTeacherToPublishedFreeCourse() throws Exception {
    directAssignment();
    mvc.perform(put("/api/admin/courses/7/chat-teacher").contentType("application/json")
        .content("{\"teacherId\":18}")).andExpect(status().isOk());
    verify(store).assign(7, 18);
    mvc.perform(put("/api/admin/courses/8/chat-teacher").contentType("application/json")
        .content("{\"teacherId\":18}")).andExpect(status().isBadRequest());
    mvc.perform(put("/api/admin/courses/7/chat-teacher").contentType("application/json")
        .content("{\"teacherId\":19}")).andExpect(status().isBadRequest());
  }
}
