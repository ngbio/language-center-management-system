package com.ntt.language_center_management.access;

import java.util.*;

public final class PermissionCatalog {
  public record Item(String code, String label, String requires) {}

  private static final Item CHAT = new Item("COURSE_CHAT", "Chat học tập", null);
  private static final Item CONSULT = new Item("CONSULT_CHAT", "Chat tư vấn", null);
  private static final Item VIEW = new Item("REQUEST_VIEW", "Xem phiếu chuyển lớp", null);
  private static final Item MESSAGES = new Item("REQUEST_CHAT", "Đọc và trả lời chat trong phiếu", "REQUEST_VIEW");
  private static final Map<String, List<Item>> ROLES = Map.of(
      "CONSULTANT", List.of(
          new Item("ENROLLMENT_VIEW", "Xem đăng ký, lớp và hóa đơn", null),
          new Item("ENROLLMENT_CREATE", "Xếp học viên vào lớp", "ENROLLMENT_VIEW"),
          new Item("ENROLLMENT_STATUS", "Cập nhật trạng thái đăng ký", "ENROLLMENT_VIEW"),
          new Item("ENROLLMENT_TRANSFER", "Chuyển lớp trực tiếp", "ENROLLMENT_VIEW"),
          new Item("REFUND_VIEW", "Xem giao dịch hoàn tiền", null),
          new Item("REFUND_CREATE", "Tạo lệnh hoàn tiền", "ENROLLMENT_VIEW"),
          new Item("REFUND_REFRESH", "Đồng bộ hoàn tiền", "REFUND_VIEW"),
          CONSULT, VIEW, MESSAGES,
          new Item("REQUEST_EDIT", "Sửa ghi chú nội bộ", "REQUEST_VIEW"),
          new Item("TRANSFER_DECIDE", "Duyệt hoặc từ chối phiếu (M1)", "REQUEST_VIEW"),
          new Item("TRANSFER_ASSIGN", "Xếp lớp theo phiếu (M1)", "REQUEST_VIEW"),
          new Item("TRANSFER_REFUND", "Hoàn chênh lệch (M1)", "REQUEST_VIEW")),
      "STUDENT", List.of(CHAT, CONSULT, VIEW, MESSAGES,
          new Item("REQUEST_CREATE", "Gửi yêu cầu chuyển lớp", "REQUEST_VIEW"),
          new Item("REQUEST_WITHDRAW", "Rút yêu cầu chuyển lớp", "REQUEST_VIEW")),
      "TEACHER", List.of(CHAT,
          new Item("ATTENDANCE_VIEW", "Xem điểm danh lớp phụ trách", null),
          new Item("ATTENDANCE_EDIT", "Ghi và sửa điểm danh", "ATTENDANCE_VIEW")));

  private PermissionCatalog() {}

  public static List<Item> items(String role) {
    if (!ROLES.containsKey(role)) throw new IllegalArgumentException("Nhóm tài khoản không hỗ trợ phân quyền");
    return ROLES.get(role);
  }

  public static Set<String> defaults(String role) {
    Set<String> codes = new TreeSet<>();
    for (Item item : items(role)) codes.add(item.code());
    return codes;
  }

  public static void validate(String role, Set<String> selected) {
    if (!defaults(role).containsAll(selected)) throw new IllegalArgumentException("Quyền ngoài nhóm tài khoản");
    for (Item item : items(role)) {
      if (selected.contains(item.code()) && item.requires() != null && !selected.contains(item.requires())) {
        throw new IllegalArgumentException("Thiếu quyền " + item.requires());
      }
    }
  }
}
