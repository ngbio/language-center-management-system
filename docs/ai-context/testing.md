# Testing context

Đối chiếu ngày 2026-12-31 với mã nguồn tại `15fc3b5` và các thay đổi TK, PQ trong workspace.

## Backend

Test nằm tại:

- Unit: `backend/language-center-management/src/test/java/.../unit/`.
- Integration: `backend/language-center-management/src/test/java/.../integration/`.
- Phân quyền và phiếu nằm riêng tại `src/test/java/com/ntt/language_center_management/access/`.
- Test config: `src/test/resources/application-test.properties`. Dùng JDK 25 cho Maven Wrapper. `MailSmokeTest` gửi thư thật khi được bật rõ ràng và cấu hình người nhận.

Chạy trong `backend/language-center-management/`:

```powershell
./mvnw.cmd test
```

Khi cần test đích danh:

```powershell
./mvnw.cmd -Dtest=UserServiceImplTest test
./mvnw.cmd -Dtest=EnrollmentControllerIntegrationTest test
./mvnw.cmd "-Dtest=AccountAccessTest,PermissionHttpTest,TransferWorkflowTest,CourseChatRepositoryTest" test
./mvnw.cmd "-Dtest=UserServiceImplTest,AdminCatalogUserControllerIntegrationTest,GoogleAuthServiceTest,GoogleAuthApiControllerIntegrationTest" test
```

- `AccountAccessTest` chạy migration PQ trên H2 chế độ MySQL và kiểm tra Hibernate đọc dữ liệu được repository ghi bằng JDBC. `PermissionHttpTest` kiểm tra quyền qua HTTP. Khi đổi schema hoặc khóa dòng, xem thêm `RowLockSqlTest` và `EnrollmentTransferQueryTest`.
- Chat học tập có `CourseChatIntegrationTest`, `CourseChatRepositoryTest` và `FirebaseChatServiceImplTest`. Khi thay Firebase Rules, kiểm tra độc lập phiên tư vấn đang mở trên môi trường thử nghiệm.
- Ưu tiên test cùng domain trước. Với thay đổi dùng chung, chạy `./mvnw.cmd verify` để kiểm tra toàn bộ backend theo CI.

## Frontend

Chạy trong `frontend/`:

```powershell
npm.cmd run lint
npm.cmd run build
npm.cmd run test:e2e
npm.cmd run test:e2e -- permissions.spec.js course-chat.spec.js critical-flows.spec.js --workers=1
```

- E2E specs: `frontend/e2e/`.
- Tự học: `LearningServiceImplTest`, `LearningControllerIntegrationTest`; E2E `frontend/e2e/learning.spec.js` mock API, không cần DB.
- Playwright tự khởi động Vite tại `127.0.0.1:4173` theo `playwright.config.js`.
- `permissions.spec.js` kiểm tra phân quyền, nhật ký, ghi chú, mất quyền chat và gửi/rút phiếu. `course-chat.spec.js` kiểm tra phân công giáo viên và hội thoại riêng. `critical-flows.spec.js` có tạo nhân viên và đăng ký lại. Các ca này dùng API giả lập, cần kiểm tra kết nối thật riêng khi nghiệm thu.
- Các spec khác gồm `google-sign-in.spec.js`, `register-password.spec.js`, `learning-experience.spec.js`, `mobile-layout.spec.js` và `ui-event.spec.js`. Đọc phần thiết lập từng spec trước khi chạy. Nếu thiếu trình duyệt, dùng `npx.cmd playwright install chromium`.
- Với thay đổi responsive, kiểm tra tối thiểu 320px, 390px, 768px và một viewport desktop.

## Chọn mức kiểm tra

- Chỉ Markdown: kiểm tra link/path và `git diff --check`.
- CSS/layout: lint, build và kiểm tra viewport liên quan.
- Một React screen: lint, build, test E2E đúng flow nếu có.
- Một service: unit test class đó; thêm integration test nếu đổi contract/transaction/security.
- Security/JWT: unit security + integration endpoint cho `401`, `403`, role đúng.
- Payment/refund: unit service + integration callback/idempotency.
- Schema/entity: test repository/service liên quan và xác minh SQL migration thủ công trên database test nếu có.

## CI

- `.github/workflows/ci.yml` chạy Maven `verify` với Java 25. Frontend dùng Node 24, `npm ci`, lint và build. Playwright cần chạy riêng.
- `.github/workflows/cd.yml` chạy sau CI thành công cho push lên `main`, triển khai backend lên Render và frontend lên Cloudflare Pages. Kiểm tra migration SQL và Firebase Rules riêng khi thay đổi hai phần này.
- Trước khi bàn giao, báo rõ lệnh đã chạy, kết quả và cảnh báo không chặn build.
- Không lặp lại toàn bộ test đã pass nếu source không đổi sau lần chạy đó.
