package com.ntt.language_center_management.service.impl;

import com.google.firebase.FirebaseApp;
import com.google.firebase.database.*;
import com.ntt.language_center_management.exception.ChatUnavailableException;
import com.ntt.language_center_management.repository.projection.ChatEnrollment;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.stereotype.Component;

/** Only the Admin SDK accesses courseChats. Clients cannot select a Firebase path. */
@Component
public class CourseChatStore {
  private final Optional<FirebaseApp> app;

  public CourseChatStore(Optional<FirebaseApp> app) {
    this.app = app;
  }

  private DatabaseReference root() {
    return FirebaseDatabase.getInstance(app.orElseThrow(
        () -> new ChatUnavailableException("Chat chưa được cấu hình trên máy chủ")))
        .getReference("courseChats");
  }

  public record Message(String id, String role, String text, long createdAt) {}

  public Map<Integer, Integer> assignments(Integer courseId) {
    var node = root().child("freeCourseTeachers");
    Map<Integer, Integer> result = new HashMap<>();
    if (courseId != null) {
      var teacher = read(node.child(courseId.toString())).getValue(Integer.class);
      if (teacher != null) result.put(courseId, teacher);
    } else {
      for (var item : read(node).getChildren()) {
        result.put(Integer.valueOf(item.getKey()), item.getValue(Integer.class));
      }
    }
    return result;
  }

  public void assign(int courseId, Integer teacherId) {
    await(root().child("freeCourseTeachers/" + courseId).setValueAsync(teacherId));
  }

  public record Summary(int courseId, int studentId, long timestamp, boolean unread) {}

  public Map<String, Summary> inbox(int userId) {
    Map<String, Summary> result = new HashMap<>();
    for (DataSnapshot item : read(root().child("inbox/" + userId)).getChildren()) {
      var last = item.child("last");
      if (!last.exists()) continue;
      boolean unread = last.child("senderId").getValue(Integer.class) != userId
          && !Objects.equals(last.child("id").getValue(), item.child("read").getValue());
      result.put(item.getKey(), new Summary(last.child("courseId").getValue(Integer.class),
          last.child("studentId").getValue(Integer.class),
          last.child("timestamp").getValue(Long.class), unread));
    }
    return result;
  }

  public boolean hasThread(int teacherId, String room) {
    return read(root().child("inbox/" + teacherId + "/" + room + "/last")).exists();
  }

  public void markRead(int userId, String room, String messageId) {
    await(root().child("inbox/" + userId + "/" + room + "/read").setValueAsync(messageId));
  }

  public Map<String, Long> activity(int courseId, int teacherId) {
    Map<String, Long> result = new HashMap<>();
    for (DataSnapshot item : read(root().child("activity/" + courseId + "/" + teacherId)).getChildren()) {
      result.put(item.getKey(), item.getValue(Long.class));
    }
    return result;
  }

  public List<Message> messages(String room, String before) {
    Query query = root().child("messages/" + room).orderByKey();
    if (before != null) query = query.endAt(before);
    List<Message> result = new ArrayList<>();
    for (DataSnapshot item : read(query.limitToLast(before == null ? 40 : 41)).getChildren()) {
      if (!item.getKey().equals(before)) {
        result.add(new Message(item.getKey(), item.child("role").getValue(String.class),
            item.child("text").getValue(String.class), item.child("createdAt").getValue(Long.class)));
      }
    }
    return result;
  }

  public void send(ChatEnrollment conversation, String role, String text) {
    DatabaseReference db = root();
    String room = conversation.roomKey();
    int courseId = conversation.courseId();
    int teacherId = conversation.teacherId();
    int studentId = conversation.studentId();
    String key = db.child("messages/" + room).push().getKey();
    Map<String, Object> last = Map.of("id", key, "timestamp", ServerValue.TIMESTAMP,
        "courseId", courseId, "studentId", studentId, "senderId", "TEACHER".equals(role) ? teacherId : studentId);
    Map<String, Object> updates = Map.of(
        "inbox/" + studentId + "/" + room + "/last", last,
        "inbox/" + teacherId + "/" + room + "/last", last,
        "messages/" + room + "/" + key,
        Map.of("role", role, "text", text, "createdAt", ServerValue.TIMESTAMP),
        "activity/" + courseId + "/" + teacherId + "/" + room, ServerValue.TIMESTAMP);
    await(db.updateChildrenAsync(updates));
  }

  private DataSnapshot read(Query query) {
    CompletableFuture<DataSnapshot> future = new CompletableFuture<>();
    ValueEventListener listener = new ValueEventListener() {
      public void onDataChange(DataSnapshot value) { future.complete(value); }
      public void onCancelled(DatabaseError error) { future.completeExceptionally(error.toException()); }
    };
    query.addValueEventListener(listener);
    try {
      return await(future);
    } finally {
      query.removeEventListener(listener);
    }
  }

  private <T> T await(Future<T> future) {
    try {
      return future.get(8, TimeUnit.SECONDS);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new ChatUnavailableException("Kết nối chat bị gián đoạn", ex);
    } catch (ExecutionException | TimeoutException ex) {
      throw new ChatUnavailableException("Chưa thể xác nhận dữ liệu chat. Vui lòng tải lại.", ex);
    }
  }
}
