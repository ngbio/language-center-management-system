# Frontend context

Đối chiếu ngày 2026-12-31 với mã nguồn tại `15fc3b5` và các thay đổi TK, PQ trong workspace.

## Stack và điểm vào

- React 19 SPA, React Router, Axios, Vite.
- Root: `frontend/`.
- Entry: `src/main.jsx` → `src/App.jsx`.
- Route map: `src/App.jsx`.
- API map và Axios clients: `src/configs/Apis.js`.
- Chuẩn hóa response/error: `src/utils/api.js`.
- Session JWT trong localStorage: `src/utils/authSession.js`.
- Base API: `VITE_API_BASE_URL`, mặc định `http://localhost:8081/api`.

## Khu vực giao diện

- Public/Student/Teacher dùng `components/public/PublicLayout.jsx`.
- Admin dùng `components/AdminLayout.jsx` và `ProtectedAdminRoute.jsx`.
- Consultant dùng `components/StaffLayout.jsx` và `ProtectedStaffRoute.jsx`.
- Màn hình nằm trong `src/screens/public`, `teacher`, `admin`, `staff`.
- Component dùng chung nằm trong `src/components`. Admin và nhân viên dùng chung `EnrollmentManagementScreen`, `RefundManagementScreen` và `access/RequestDesk.jsx`. Tái sử dụng các thành phần trong `components/AdminUi.jsx` khi sửa giao diện quản trị.
- `/admin/users` mở `UsersScreen.jsx` và `access/PermissionDialog.jsx`. Khi tạo nhân viên gửi `roleCode: "CONSULTANT"` và bỏ mật khẩu. `/admin/audit` dùng `AuditScreen.jsx`, tách riêng với `/admin/system-logs`.
- Học viên gửi lý do từ `RequestButton.jsx` ở `/lich-su-dang-ky` và mở `/yeu-cau-cua-toi` với `<RequestDesk student />`. Admin và nhân viên mở `/admin/requests` hoặc `/staff/requests`. Ghi chú nội bộ chỉ dành cho phía quản lý.
- Tự học: `LearningScreen.jsx` tại `/on-tap/:courseId`; `LearningAdminScreen.jsx` tại `/admin/courses/:courseId/contents/:contentId/practice`.
- Link vào học từ MyCourses/CourseDetail; quản trị từ CourseCurriculumAdminScreen. CSS riêng `Learning.css` và `LearningExperience.css`.
- Nội dung HTML ôn tập được cách ly trong iframe sandbox; khách dùng API public, student dùng authApis và lưu lịch sử.

## CSS

- `src/index.css`: reset và global primitives.
- `src/App.css`: Admin/Staff, table, form, modal, dashboard; breakpoint workspace chính `780px`.
- `src/styles/PublicSite.css`: Public/Student/Teacher; menu mobile chính `900px`, phone `620px` và `420px`.
- CSS chuyên biệt: `Attendance.css`, `Chat.css`, `StudentCourses.css`, `StudentNotifications.css`, `ImageUpload.css`, `ChangePasswordScreen.css`.
- Phân quyền và phiếu dùng `src/access/access.css`, chat học tập dùng `src/styles/CourseChat.css`. Xem cả `PublicPolish.css` khi sửa giao diện public. Giữ tên class và breakpoint của khu vực đang sửa.
- Trước khi thêm selector mới, dùng `rg -n "className|selector" frontend/src` để tránh trùng.

## Authentication phía client

- Một session dùng các key `token`, `role`, `email`.
- `authApis()` gắn Bearer token và xóa session khi nhận `401`.
- Role hợp lệ trong UI: `ADMIN`, `CONSULTANT`, `STUDENT`, `TEACHER`.
- `AccessProvider` bọc `Routes` và tải `/me/permissions` với tài khoản ngoài Admin khi có token, khi đổi đường dẫn, sau mỗi 5 giây, lúc focus và khi nhận sự kiện `permission-denied` do HTTP 403.
- Theo mẫu `const can = useAccess()` rồi kiểm tra `can("REQUEST_CHAT")` trước khi tải dữ liệu và hiển thị thao tác. Admin được hook cho phép, các vai trò khác chờ dữ liệu khớp token. Backend vẫn kiểm tra từng API.
- Dùng function component và hook như màn hình lân cận. Dọn timer, listener và hủy request bằng `AbortController` khi đổi tài khoản, phiếu hoặc unmount. Xem `AccessProvider.jsx` và `useLearningInbox.js`.

## Tích hợp ngoài

- Chat tư vấn dùng `CONSULT_CHAT`, `src/services/firebaseChat.js`, `StudentChatBubble.jsx` và `ConsultantChatScreen.jsx`.
- Chat học tập dùng `COURSE_CHAT`. `/tin-nhan-hoc-tap` mở `LearningMessagesScreen.jsx`. `components/chat/useLearningInbox.js` và `CourseChat.jsx` gọi API `/chat/courses` qua `authApis()`.
- Chat phiếu dùng `REQUEST_CHAT` và các URL `requests/{id}/messages` trong `RequestDesk.jsx`. Đăng nhập Google dùng `src/services/googleAuth.js`, cấu hình chung ở `src/configs/firebase.js`.
- Cấu hình Firebase lấy từ các biến `VITE_FIREBASE_*` trong `.env`.
- Upload ảnh gọi endpoint `/uploads/images`; backend lưu qua Cloudinary.

## Cách đọc theo tác vụ

- Route/navigation: đọc `App.jsx` và layout tương ứng.
- Tìm key trong `endpoints` của `Apis.js` và nơi sử dụng. Một số URL của `src/access/` viết trực tiếp trong component. Base URL đã có `/api`. Dùng Axios mặc định cho API public, `authApis()` cho phiên đăng nhập, `apiData` và `apiError` để đọc kết quả. Dùng `formatDate`, `formatDateTime`, `formatMoney` từ `utils/api.js`.
- Responsive: mở layout + file CSS của khu vực; kiểm tra ở 320, 390, 768 và desktop.
- Chat: xác định luồng tư vấn, học tập hoặc phiếu trước khi chọn service và CSS.
- Không quét tất cả screen nếu chỉ sửa một route.

## Lệnh thường dùng

Chạy trong `frontend/`:

```powershell
npm.cmd run dev
npm.cmd run lint
npm.cmd run build
npm.cmd run test:e2e
```

Trên PowerShell của máy này nên dùng `npm.cmd` vì execution policy có thể chặn `npm.ps1`.
