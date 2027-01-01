# Backend context

Đối chiếu ngày 2026-12-31 với mã nguồn tại `15fc3b5` và các thay đổi TK, PQ trong workspace.

## Stack và điểm vào

- Java 25, Spring Boot 4.1, Spring MVC, Spring Security, Spring Data JPA, `JdbcTemplate`, MySQL/TiDB.
- Root: `backend/language-center-management/`.
- Main class: `src/main/java/com/ntt/language_center_management/LanguageCenterManagementApplication.java`.
- Cấu hình runtime: `src/main/resources/application.properties`.
- Server mặc định: `8081`; API prefix: `/api`.
- Hibernate `ddl-auto=none`: schema không được tự tạo/cập nhật từ entity.

## Luồng request

```text
HTTP → Security/JWT filter → Controller → Service → Repository (JPA hoặc JDBC) → MySQL hoặc TiDB
                                  ↓          ↓
                                 DTO       Mapper/Event/Integration
```

- Theo cấu trúc package đang sửa. Inject phụ thuộc qua constructor, khai báo trường `private final`, dùng `@Valid` cho đầu vào và trả `ApiResponse<T>` cho JSON thông thường. Giữ hợp đồng riêng của callback và file tải xuống.
- Khi thêm quy tắc, tìm lớp trong `policy/` và `validation/` trước. Ví dụ `AccountUniquenessValidator.validate` nhận email và username đã chuẩn hóa. Luồng đăng ký dùng `EnrollmentFactory`, các bước validation và `EnrollmentLifecycle`.
- Business rule, ownership và transaction đặt trong service.
- Repository dùng Spring Data JPA hoặc JDBC tham số hóa. Projection nằm ở `repository/projection`.
- Request/response model tách trong `dto/request` và `dto/response`.
- Exception API xử lý tập trung tại `exception/GlobalExceptionHandler.java`.

## Lombok

- Dùng `@RequiredArgsConstructor` cho constructor chỉ gán dependency vào các trường `private final`. Thứ tự tham số theo thứ tự khai báo trường. Giữ constructor tường minh nếu có `@Value`, chuyển đổi dữ liệu, kiểm tra đầu vào hoặc gọi constructor lớp cha.
- Dùng `@Getter`, `@Setter` cho accessor đơn giản của DTO và entity. Giữ nguyên tên thuộc tính boolean hiện có và phạm vi truy cập bằng `AccessLevel` khi cần. Record đã có accessor. Entity PQ chỉ đọc không có setter.
- Dùng `@NoArgsConstructor` với phạm vi phù hợp cho entity JPA và lớp tiện ích. Giữ logic `equals`, `hashCode`, `toString` của entity để tránh duyệt quan hệ hoặc ghi dữ liệu nhạy cảm vào log.
- Dùng `@Slf4j` và biến `log` cho logger SLF4J của lớp.

## Controller theo quyền

- `controller/publicapi`: catalog công khai.
- `controller/student`: dữ liệu và hành động của học viên hiện tại.
- `controller/teacher`: lớp, khóa học, hồ sơ và điểm danh của giáo viên.
- `controller/admin`: catalog, user, dashboard, log hệ thống.
- `controller/management`: nghiệp vụ Admin/Consultant và lịch học.
- `controller/chat`, `controller/media` xử lý token tư vấn, chat học tập và upload ảnh.
- `controller/access` có `PermissionsController` và `TransferDeskController`. Các controller này dùng record nội bộ cho request nhỏ và gọi các interface `PermissionService`, `AuditService` và `TransferRequestService`.

Quyền URL cuối cùng nằm trong `config/SecurityConfig.java`. Service vẫn phải kiểm tra ownership của dữ liệu.

## Domain service

- Catalog: `LanguageService`, `LevelService`, `CourseService`, `CourseCurriculumService`, `RoomService`.
- Tự học: `LearningService` / `LearningServiceImpl`, DTO nhóm `LearningRequest` và `LearningResponse`.
- Lớp/lịch/buổi học: `CourseClassService`, `ClassScheduleService`, `LessonService`.
- Đăng ký/tài chính: `EnrollmentService`, `PaymentService`, `BillingService`, `InvoicePdfService`.
- Điểm danh: `AttendanceService`.
- Tài khoản: `UserService`, `TeacherService`, `PasswordResetService`.
- Hỗ trợ: `NotificationService`, `FirebaseChatService`, `ImageUploadService`, `DashboardService`, `SystemLogService`.
- Scheduler: `EnrollmentExpirationServiceImpl`, `LessonCompletionScheduler`, `LessonReminderScheduler`.

Đa số domain tách interface ở `service/` và implementation ở `service/impl/`. Giữ cách tổ chức của module khi mở rộng. `GoogleAuthService` là lớp cụ thể.

- `PermissionServiceImpl` đọc quyền theo tài khoản qua `AccountPermissionRepository`. `access/PermissionCatalog` định nghĩa quyền mặc định. `LegacyPermissions` là MVC interceptor kiểm tra API cũ. `AuditServiceImpl` dùng `BusinessAuditRepository` để ghi người thực hiện, đối tượng, phiếu và kết quả vào `business_audit`. Ghi từ chối qua `denied` dùng `REQUIRES_NEW`.
- `TransferRequestServiceImpl` quản lý phiếu qua `ServiceRequestRepository` và `RequestMessageRepository`. `TransferMaintenanceScheduler` trong `service/impl` dùng `TransferNotificationRepository` để gửi lại thông báo sau commit. Đặt SQL và `JdbcTemplate` của PQ và chuyển lớp trong `repository/`. Giữ kiểm tra chủ phiếu, trạng thái và phiên bản trong transaction. Bốn entity PQ là mô hình đọc `@Immutable`.
- `learning/` chứa chiến lược chấm bài và tính lịch ôn. `invoice/` chứa `InvoiceExportService` và renderer HTML/PDF.

## Tích hợp ngoài

- MoMo và ZaloPay được chọn qua `PaymentGatewayRegistry` và `RefundGatewayRegistry` trong `payment/`. Giữ ranh giới transaction của `TransactionExecutor` khi gọi cổng.
- Email: `MailGateway`, `BrevoMailGateway`, `SmtpMailGateway`; sự kiện email trong `event/`.
- Ảnh: Cloudinary qua `ImageUploadService` và `config/CloudinaryConfig.java`.
- Chat tư vấn cấp custom token qua `FirebaseChatService`. Chat học tập đi qua `CourseChatController` và `CourseChatStore` dùng Firebase Admin SDK. Admin gán giáo viên cho khóa miễn phí qua `GET|PUT /api/admin/courses/{courseId}/chat-teacher`. Tin nhắn phiếu lưu trong SQL.
- Invoice PDF: `InvoicePdfServiceImpl`, PDFBox và font Noto Sans trong resources.

## Quy tắc quan trọng

- Tự học: public `/api/public/learning`, student `/api/students/me/learning`, admin `/api/admin/learning`.
- Quiz chấm ở server; DTO public không chứa đáp án/giải thích trước khi nộp. Khách free chấm tức thời không lưu DB.
- Khóa quiz khi bắt đầu lượt làm để giữ giới hạn, khóa lượt làm khi nộp; tiếp tục lượt chưa nộp thay vì tạo mới.
- Câu hỏi chỉ sửa khi quiz DRAFT và chưa có attempt. Sau khi có attempt không đổi điểm đạt/giới hạn.
- `PublicQuizRateLimiter`: tối đa 20 lần nộp/phút/IP trên mỗi backend instance, không tin X-Forwarded-For.

- API stateless, xác thực bằng Bearer JWT.
- Transaction nhiều bước phải rollback toàn bộ khi validation thất bại.
- Theo cách xử lý thời gian của module. `ApplicationClockConfig` cung cấp `Clock` cho policy và factory. Kiểm tra `ApplicationDateTimeUtils` và `APP_TIME_ZONE` khi đổi ngày giờ, mặc định `Asia/Ho_Chi_Minh`.
- Frontend không được tự xác nhận payment thành công.
- Không đưa credential thanh toán, Firebase, Cloudinary hoặc mail vào Git.

## Cách đọc theo tác vụ

Tìm endpoint → controller và DTO → service → policy, mapper, repository hoặc SQL liên quan → test cùng domain. Nếu đổi route hoặc quyền, kiểm tra cả `SecurityConfig`, `LegacyPermissions`, `PermissionCatalog` và màn hình gọi API. Giữ cách đặt tên, import và định dạng của file lân cận, tránh format lại phần ngoài phạm vi.
