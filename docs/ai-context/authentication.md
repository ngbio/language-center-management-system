# Authentication context

Đối chiếu ngày 2026-12-31 với mã nguồn tại `15fc3b5` và các thay đổi TK, PQ trong workspace.

## Thành phần chính

- HTTP authorization: `config/SecurityConfig.java`.
- JWT parsing/signing: `util/JwtUtils.java`.
- Bearer filter: `filters/JwtFilter.java`.
- Current identity helper: `security/CurrentUserResolver.java`.
- Account business logic: `service/UserService.java` và `service/impl/UserServiceImpl.java`.
- Frontend session: `frontend/src/utils/authSession.js`.
- Frontend Axios auth client: `frontend/src/configs/Apis.js`.

## Roles

- `ADMIN` quản trị tài khoản, quyền và nhật ký. Không thuộc ba nhóm chỉnh quyền cá nhân trong `PermissionCatalog`.
- `CONSULTANT` quản lý đăng ký, hoàn tiền, chat tư vấn và phiếu chuyển lớp theo quyền hiệu lực.
- `STUDENT`: hồ sơ, enrollment, payment, khóa/lớp và điểm danh của bản thân.
- `TEACHER`: lớp được phân công, lesson, attendance và hồ sơ giáo viên.

Quyền cá nhân nằm ở `access/PermissionCatalog.java` và `service/impl/PermissionServiceImpl.java`. Tài khoản mới nhận toàn bộ quyền của vai trò. Khi lưu, Admin gửi tập quyền được chọn. Backend kiểm tra `requires` và chỉ lưu các quyền đã bỏ. Quyền mới thêm vào danh mục mặc định có hiệu lực cả với tài khoản cũ chưa bị loại quyền đó.

- Học viên có quyền chat tư vấn, chat học tập và thao tác trên phiếu của mình. Giảng viên có chat học tập và điểm danh lớp phụ trách.
- Kiểm tra thứ tự matcher trong `SecurityConfig`, sau đó xem `LegacyPermissions.permission` theo HTTP method và mẫu URL của Spring MVC. Với phiếu, `TransferRequestServiceImpl` gọi `PermissionService.require` và kiểm tra chủ phiếu.
- Khi thu hồi quyền, API đọc lại quyền ở yêu cầu tiếp theo. Chat tư vấn đang kết nối trực tiếp cần cả cờ `chatBlocked/lcm-user-{id}` và `firebase-database.rules.json` trên đúng dự án Firebase. Kiểm tra cấu hình Firebase khi thử thu hồi trên phiên đang mở.

## Endpoint auth

- `POST /api/auth/login` dùng tài khoản nội bộ. Matcher cho `GET /api/auth/me` và `PUT /api/auth/change-password` yêu cầu xác thực và đứng trước `/api/auth/**`.
- `POST /api/auth/google` nhận `idToken` từ `frontend/src/services/googleAuth.js`. `GoogleAuthService` xác minh token Firebase, nhà cung cấp Google và email. Liên kết lần đầu với email đã có cần mật khẩu hiện tại. Lần sau tra Firebase UID. Chỉ cho phép `STUDENT` hoặc `TEACHER` đang hoạt động, tài khoản tạo mới là `STUDENT`. Sau đăng nhập dùng JWT của ứng dụng.
- Tự học miễn phí: GET `/api/public/learning/**`, POST `/api/public/learning/quizzes/*/evaluate`; service vẫn kiểm tra khóa ACTIVE/PUBLISHED/free.
- Lịch sử tự học: `/api/students/me/learning/**` chỉ STUDENT và kiểm tra owner; `/api/admin/learning/**` chỉ ADMIN.
- Admin login: `POST /api/admin/auth/login`.
- Staff login: `POST /api/staff/auth/login`.
- Current account: `GET /api/auth/me`.
- Change password: `PUT /api/auth/change-password`.
- Forgot/reset password nằm dưới `/api/auth/` và dùng `PasswordResetService`.
- `POST /api/admin/users` dùng `AdminStaffAccountRequest`. Khi tạo `CONSULTANT`, UI bỏ trường mật khẩu và backend băm mật khẩu mặc định `123456` bằng BCrypt. Khi tạo `ADMIN`, giữ kiểm tra mật khẩu từ request. Kiểm tra trùng email và username bằng `AccountUniquenessValidator`.
- `GET /api/me/permissions` trả quyền hiện tại. Admin dùng `GET /api/admin/permissions`, `GET|PUT /api/admin/users/{id}/permissions` và `GET /api/admin/audit-logs`. Khi lưu gửi `version`, `permissions`, `reason`. Nếu phiên bản cũ, tải lại trước khi sửa.

Ưu tiên controller và DTO cho hợp đồng API. Đối chiếu thêm `docs/API_DOCUMENTATION.md` khi cần.

## Session phía frontend

- localStorage keys: `token`, `role`, `email`.
- `isTokenActive` đọc claim `exp` của JWT để tránh dùng token hết hạn.
- Axios interceptor xóa session và chuyển về trang login phù hợp khi nhận `401`.
- Khi nhận `403`, `authApis()` phát `permission-denied` để `AccessProvider` tải lại quyền và giữ phiên hiện tại.
- Frontend route guard không thay thế backend authorization.

## Password reset

```text
email → tạo token một lần → gửi link frontend → validate token
      → đặt mật khẩu mới → vô hiệu hóa token/JWT cũ → gửi thông báo
```

- Service: `PasswordResetService` / `PasswordResetServiceImpl`.
- Entity/repository: `PasswordResetToken`, `PasswordResetTokenRepository`.
- Mail event/gateway nằm trong `event/` và `service/impl/`.
- Frontend: `ForgotPasswordScreen.jsx`, `ResetPasswordScreen.jsx`.
- Database cũ cần migration `migrate_add_password_reset_mysql.sql`.

## Quy tắc an toàn

- Mật khẩu phải hash bằng BCrypt; không log password hoặc reset token.
- `401` dành cho thiếu/sai authentication; `403` dành cho đã xác thực nhưng thiếu quyền.
- Khi thêm endpoint, cập nhật `SecurityConfig` có chủ đích và kiểm tra ownership trong service.
- Không dùng email/role do client gửi để thay cho identity trong JWT.
- Test cả token hết hạn, sai role, truy cập chéo tài nguyên và token reset dùng lại.
