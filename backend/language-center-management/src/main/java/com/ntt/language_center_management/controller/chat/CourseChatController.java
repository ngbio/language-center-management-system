package com.ntt.language_center_management.controller.chat;

import com.ntt.language_center_management.dto.response.ApiResponse;
import com.ntt.language_center_management.dto.response.UserResponse;
import com.ntt.language_center_management.exception.ForbiddenException;
import com.ntt.language_center_management.repository.EnrollmentRepository;
import com.ntt.language_center_management.repository.CourseClassRepository;
import com.ntt.language_center_management.repository.CourseRepository;
import com.ntt.language_center_management.repository.TeacherRepository;
import com.ntt.language_center_management.repository.UserRepository;
import com.ntt.language_center_management.repository.projection.ChatEnrollment;
import com.ntt.language_center_management.repository.projection.ChatTeacher;
import com.ntt.language_center_management.service.UserService;
import com.ntt.language_center_management.service.impl.CourseChatStore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat/courses")
public class CourseChatController {
  private final EnrollmentRepository enrollments;
  private final CourseClassRepository classes;
  private final CourseRepository courses;
  private final TeacherRepository teachers;
  private final UserRepository accounts;
  private final UserService users;
  private final CourseChatStore store;

  public CourseChatController(EnrollmentRepository enrollments, UserService users, CourseChatStore store,
                              CourseClassRepository classes, UserRepository accounts,
                              CourseRepository courses, TeacherRepository teachers) {
    this.courses = courses;
    this.teachers = teachers;
    this.enrollments = enrollments;
    this.classes = classes;
    this.accounts = accounts;
    this.users = users;
    this.store = store;
  }

  public record Conversation(Integer enrollmentId, String roomKey, String className, String partnerName,
                             long lastActivity, int courseId, String courseName, boolean unread) {}
  public record SendRequest(@NotBlank @Size(max = 2000) String text) {}

  @GetMapping({"", "/{courseId}"})
  public ApiResponse<List<Conversation>> list(@PathVariable(required = false) Integer courseId, Principal principal) {
    UserResponse user = users.getCurrentUserProfile(principal);
    boolean teacher = "TEACHER".equals(user.roleCode());
    var rooms = new ArrayList<>(enrollments.findChatEnrollments(courseId, null, user.id(), teacher));
    Map<String, Long> activity = teacher && courseId != null && !rooms.isEmpty()
        ? store.activity(courseId, user.id()) : Map.of();
    var inbox = store.inbox(user.id());
    var freeTeachers = freeTeachers(courseId, teacher ? user.id() : null);
    if (teacher) {
      // Free-course students only appear after they initiate a conversation.
      Map<Integer, ChatTeacher> byCourse = new HashMap<>();
      freeTeachers.forEach(t -> byCourse.put(t.courseId(), t));
      Map<Integer, List<ChatTeacher>> initiated = new HashMap<>();
      inbox.forEach((key, summary) -> {
        var assigned = byCourse.get(summary.courseId());
        if (assigned != null && assigned.conversation(summary.studentId(), null).roomKey().equals(key)) {
          initiated.computeIfAbsent(summary.studentId(), ignored -> new ArrayList<>())
              .add(assigned);
        }
      });
      if (!initiated.isEmpty()) {
        for (var student : accounts.activeChatStudents(initiated.keySet())) {
          for (var thread : initiated.get(student.getId())) {
            rooms.add(thread.conversation(student.getId(), student.getFullName()));
          }
        }
      }
    } else {
      for (var t : freeTeachers) {
        var free = t.conversation(user.id(), user.fullName());
        if (inbox.containsKey(free.roomKey()) || rooms.stream().noneMatch(r ->
            r.courseId().equals(t.courseId()) && r.teacherId().equals(t.teacherId()))) rooms.add(free);
      }
    }
    var data = rooms.stream().map(room -> {
          var summary = inbox.get(room.roomKey());
          return new Conversation(room.enrollmentId(), room.roomKey(), room.className(),
              teacher ? room.studentName() : room.teacherName(),
              summary == null ? activity.getOrDefault(room.roomKey(), 0L) : summary.timestamp(),
              room.courseId(), room.courseName(), summary != null && summary.unread());
        })
        .sorted(Comparator.comparingLong(Conversation::lastActivity).reversed()).toList();
    return new ApiResponse<>(200, "OK", data);
  }

  @GetMapping("/{courseId}/{enrollmentId}/{roomKey}/messages")
  public ApiResponse<List<CourseChatStore.Message>> messages(@PathVariable Integer courseId,
      @PathVariable String enrollmentId, @PathVariable String roomKey,
      @RequestParam(required = false) String before, Principal principal) {
    if (before != null && !before.matches("[A-Za-z0-9_-]{20}")) {
      throw new IllegalArgumentException("Mốc tin nhắn không hợp lệ");
    }
    var room = room(courseId, enrollmentId, roomKey, users.getCurrentUserProfile(principal));
    return new ApiResponse<>(200, "OK", store.messages(room.roomKey(), before));
  }

  @PostMapping("/{courseId}/{enrollmentId}/{roomKey}/messages")
  public ApiResponse<Void> send(@PathVariable Integer courseId, @PathVariable String enrollmentId,
      @PathVariable String roomKey, @Valid @RequestBody SendRequest request, Principal principal) {
    var user = users.getCurrentUserProfile(principal);
    var room = room(courseId, enrollmentId, roomKey, user);
    store.send(room, user.roleCode(), request.text().strip());
    return new ApiResponse<>(200, "Đã gửi", null);
  }

  @PostMapping("/{courseId}/{enrollmentId}/{roomKey}/read/{messageId}")
  public ApiResponse<Void> markRead(@PathVariable Integer courseId, @PathVariable String enrollmentId,
      @PathVariable String roomKey, @PathVariable String messageId, Principal principal) {
    if (!messageId.matches("[A-Za-z0-9_-]{20}")) throw new IllegalArgumentException("Mã tin nhắn không hợp lệ");
    var user = users.getCurrentUserProfile(principal);
    var room = room(courseId, enrollmentId, roomKey, user);
    store.markRead(user.id(), room.roomKey(), messageId);
    return new ApiResponse<>(200, "Đã đọc", null);
  }

  private Set<ChatTeacher> freeTeachers(Integer courseId, Integer teacherUserId) {
    var contacts = new LinkedHashSet<>(classes.freeChatTeachers(courseId, teacherUserId));
    var assigned = store.assignments(courseId);
    if (assigned.isEmpty()) return contacts;
    var active = new HashMap<Integer, TeacherRepository.ChatContact>();
    for (var t : teachers.activeChatContacts(new HashSet<>(assigned.values()))) {
      if (teacherUserId == null || teacherUserId.equals(t.getUserId())) active.put(t.getId(), t);
    }
    for (var course : courses.publishedFreeCourses(assigned.keySet())) {
      var t = active.get(assigned.get(course.getId()));
      if (t != null) contacts.add(new ChatTeacher(course.getId(), course.getCourseName(), t.getUserId(), t.getFullName()));
    }
    return contacts;
  }

  private ChatEnrollment room(int courseId, String enrollmentId, String roomKey, UserResponse user) {
    boolean teacher = "TEACHER".equals(user.roleCode());
    if ("free".equals(enrollmentId)) {
      if (roomKey.matches("free-[0-9]+-[0-9]+-[0-9]+")) {
        int studentId = Integer.parseInt(roomKey.split("-")[2]);
        for (var t : freeTeachers(courseId, teacher ? user.id() : null)) {
          var free = t.conversation(studentId, null);
          if (!free.roomKey().equals(roomKey)) continue;
          if (!teacher && user.id() == studentId) return free;
          if (teacher && store.hasThread(user.id(), roomKey)
              && !accounts.activeChatStudents(Set.of(studentId)).isEmpty()) return free;
        }
      }
      throw new ForbiddenException("Bạn không có quyền truy cập cuộc trò chuyện này");
    }
    return enrollments.findChatEnrollments(courseId, Integer.valueOf(enrollmentId), user.id(), teacher)
        .stream().filter(r -> r.roomKey().equals(roomKey)).findFirst()
        .orElseThrow(() -> new ForbiddenException("Lớp hoặc giảng viên đã thay đổi. Hãy mở lại cuộc trò chuyện."));
  }
}
