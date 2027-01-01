# Database context

Đối chiếu ngày 2026-12-31 với mã nguồn tại `15fc3b5` và các thay đổi TK, PQ trong workspace.

## Nguồn dữ liệu

Các file SQL nằm trong `data/`. Kiểm tra `SELECT DATABASE()` trước khi chạy và đọc phần đầu từng script.

- `data/database_language_center_mysql.sql` dùng cho cài mới. File có `DROP DATABASE IF EXISTS LanguageCenterDB` nên sẽ xóa dữ liệu hiện có khi chạy lại.
- Migration password reset cho database cũ: `migrate_add_password_reset_mysql.sql`.
- `migrate_add_google_sign_in_mysql.sql` tạo `google_account` và chỉ định `USE LanguageCenterDB`.
- `migrate_allow_enrollment_reregistration_mysql.sql` thay unique index cũ một lần. Kiểm tra tên index trước khi áp dụng.
- `migrate_user_permissions_mysql.sql` tạo 4 bảng PQ bằng `IF NOT EXISTS`. Script dùng database của kết nối. Chọn `USE LanguageCenterDB;` nếu đây là schema đích. Lệnh tạo bảng không sửa cột sai ở bảng đã tồn tại.
- Dữ liệu mẫu nằm trong `data/seed_*.sql`. Kiểm tra file có sẵn ở bản checkout trước khi dùng.
- Migration tự học cho DB cũ: `migrate_add_learning_review_mysql.sql` (chạy một lần, chọn đúng database).
- JPA entity: `backend/language-center-management/src/main/java/com/ntt/language_center_management/entity/`.
- Hibernate không tự sửa schema (`spring.jpa.hibernate.ddl-auto=none`).

## Nhóm bảng

- Identity: `role`, `user`, `student`, `teacher`, `google_account`, `password_reset_token`, `account_permissions`.
- Catalog: `language`, `level`, `course`, `course_section`, `course_content`.
- Vận hành lớp: `room`, `courseclass`, `classschedule`, `lesson`.
- Đăng ký/tài chính: `enrollment`, `payment`, `refund`.
- Học tập: `attendance`, `notification`.
- Tự học: `flashcard`, `flashcard_review`, `quiz`, `quiz_question`, `quiz_option`, `quiz_attempt`, `quiz_attempt_answer`.
- Phiếu chuyển lớp và chat phiếu dùng `service_requests`, `request_messages`.
- `system_logs` ghi log hệ thống. `business_audit` ghi thao tác nghiệp vụ, phân biệt `actor_id`, `target_user_id` và `request_id`.

## Quan hệ chính

```text
role → user → student/teacher
language → level → course → course_section → course_content
course → courseclass → classschedule → lesson
teacher → courseclass
room → classschedule
student + courseclass → enrollment
enrollment → payment/refund/attendance
lesson → attendance
user → notification/password_reset_token/google_account/system_logs
service_requests.id ← request_messages.request_id
```

- `account_permissions.user_id` là khóa chính. `role_code`, `denials_csv` và `revision` dùng để tính quyền và tránh ghi đè. Tài khoản chưa có dòng cấu hình dùng quyền mặc định.
- `AccountPermission`, `BusinessAudit`, `ServiceRequest`, `RequestMessage` ánh xạ chỉ đọc. Trong 4 bảng PQ, chỉ `RequestMessage.request` ánh xạ khóa ngoại đến phiếu. Các ID khác là giá trị vô hướng. Đối chiếu SQL trong `repository/AccountPermissionRepository`, `BusinessAuditRepository`, `ServiceRequestRepository`, `RequestMessageRepository` và `TransferNotificationRepository` khi sửa cột.
- Chat học tập và phân công giáo viên cho khóa miễn phí lưu dưới `courseChats` trong Firebase Realtime Database. Tra `CourseChatStore` để biết cấu trúc.

## Quy tắc thay đổi schema

1. Xác định thay đổi dành cho database mới, database đang tồn tại hay cả hai.
2. Cập nhật entity và DTO/service liên quan cùng schema.
3. Nếu production đã có dữ liệu, tạo migration idempotent hoặc có hướng dẫn chạy một lần; không chỉ sửa file schema gốc.
4. Kiểm tra foreign key, unique constraint, index, giá trị enum và nullability.
5. Không sửa seed không liên quan và không ghi secret vào SQL.

## Cách đọc tiết kiệm

- Tìm bảng và khóa ngoại bằng `rg -n "CREATE TABLE (IF NOT EXISTS )?service_requests|REFERENCES service_requests" data/database_language_center_mysql.sql`. Thay `service_requests` bằng tên bảng cần tra.
- Chỉ mở đoạn `CREATE TABLE` tương ứng và entity liên quan.
- Với API payload, ưu tiên DTO; không suy đoán JSON trực tiếp từ cột database.
- Với enum, đọc class trong package `enums` và constraint/default trong schema.

## Điểm dễ sai

- `TiDbCompatibleMySQLDialect` giữ `FOR UPDATE` và bỏ danh sách alias sau `OF`. Khi sửa khóa dòng, chạy `RowLockSqlTest`.
- `enrollment.active_slot` là cột sinh tự động. `PENDING` và `CONFIRMED` dùng giá trị 1, các trạng thái khác dùng NULL. Unique theo học viên, lớp và slot cho phép đăng ký lại sau hủy mà vẫn giữ lịch sử.
- `service_requests.open_enrollment_id` là unique và cho phép NULL. Khi rút phiếu, xóa giá trị này và tăng `revision` để cho phép gửi yêu cầu sau.
- Entity class dùng tên `Courseclass` và `Classschedule`, trong khi khái niệm nghiệp vụ thường viết CourseClass/ClassSchedule.
- Payment và enrollment có trạng thái riêng; không đồng nhất hai trạng thái bằng suy đoán.
- Refund tham chiếu cả enrollment, payment và user xử lý.
- Attendance gắn với lesson và enrollment, không gắn trực tiếp student.
- Password reset token bị vô hiệu hóa theo vòng đời riêng; không dùng lại token cũ.
- Flashcard và quiz thuộc `course_content`; lịch ôn/lượt làm thuộc `student`, dùng được cho khóa miễn phí không có lớp/enrollment.
- Không có bảng tiến độ. Khóa có học phí kiểm tra enrollment CONFIRMED + PAID khi truy cập.
- Foreign key giữ lịch sử quiz; nội dung có flashcard/quiz không được xóa cứng. Gỡ xuất bản/lưu trữ để ẩn.
