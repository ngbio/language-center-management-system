# Language Center Management API

Tài liệu này mô tả các API hiện có trong backend tại thời điểm cập nhật **06/09/2026**.

## 1. Thông tin chung

- Base URL mặc định: `http://localhost:8081/api`
- Content-Type: `application/json`
- Xác thực: JWT Bearer Token
- Swagger UI: `http://localhost:8081/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8081/v3/api-docs`

Header dành cho API yêu cầu đăng nhập:

```http
Authorization: Bearer <token>
Content-Type: application/json
```

### Upload ảnh lên Cloudinary

`POST /uploads/images?purpose={purpose}` sử dụng `multipart/form-data` với trường file tên `file`.

- `STUDENT_AVATAR`: chỉ Student được upload.
- `COURSE_THUMBNAIL`, `COURSE_BANNER`: chỉ Admin được upload.
- Hỗ trợ JPG, PNG, WebP, GIF; tối đa 5 MB.
- Response trả `url`, `publicId`, định dạng, kích thước ảnh và số byte. URL được gán vào form hồ sơ hoặc khóa học trước khi lưu dữ liệu.

### Cấu trúc response chung

```json
{
  "status": 200,
  "message": "Thông báo kết quả",
  "data": {}
}
```

Response phân trang:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

### Quyền sử dụng

| Ký hiệu | Ý nghĩa |
|---|---|
| Public | Không cần đăng nhập |
| Authenticated | Mọi tài khoản đã đăng nhập |
| STUDENT | Chỉ học viên |
| TEACHER | Chỉ giáo viên |
| CONSULTANT | Chỉ tư vấn viên |
| ADMIN | Chỉ quản trị viên |

Các mã lỗi thường gặp: `400` dữ liệu không hợp lệ, `401` chưa xác thực, `403` không có quyền, `404` không tìm thấy, `409` trùng dữ liệu.

---

## 2. Authentication

### POST `/auth/login`

- Quyền: Public
- Công dụng: đăng nhập chung cho `STUDENT` và `TEACHER`; tài khoản Admin không được đăng nhập qua cổng này.

```json
{
  "email": "student@example.com",
  "password": "Student@123"
}
```

Response `data`:

```json
{
  "token": "jwt-token",
  "userId": 1,
  "email": "student@example.com",
  "role": "Học viên",
  "roleCode": "STUDENT"
}
```

### POST `/admin/auth/login`

- Quyền: Public
- Công dụng: đăng nhập riêng cho `ADMIN`.
- Request và response giống `/auth/login`.

### POST `/auth/register`

- Quyền: Public
- Công dụng: đăng ký tài khoản học viên.
- Email phải có cấu trúc hợp lệ như `ten@mien.com`.
- Mật khẩu phải có 8-100 ký tự, bao gồm chữ thường, chữ số và ký tự đặc biệt.
- Số điện thoại bắt buộc gồm đúng 10 chữ số và bắt đầu bằng `0`.

```json
{
  "username": "nguyenvana",
  "password": "Student@123",
  "fullName": "Nguyễn Văn A",
  "email": "student@example.com",
  "phoneNumber": "0900000000",
  "address": "TP. Hồ Chí Minh",
  "dateOfBirth": "2000-01-01",
  "gender": "MALE",
  "avatar": "https://example.com/avatar.jpg"
}
```

`gender`: `MALE`, `FEMALE`, `OTHER`.

### POST `/auth/forgot-password`

- Quyền: Public.
- Công dụng: yêu cầu gửi liên kết đặt lại mật khẩu đến email tài khoản ACTIVE.
- Response luôn dùng thông báo chung để không tiết lộ email có tồn tại hay không.
- Mỗi tài khoản chỉ nhận một yêu cầu trong thời gian cooldown cấu hình; liên kết cũ bị vô hiệu khi tạo liên kết mới.

```json
{
  "email": "student@example.com"
}
```

### GET `/auth/reset-password/validate?token={token}`

- Quyền: Public.
- Công dụng: frontend kiểm tra token còn hạn và chưa được sử dụng trước khi hiện form mật khẩu mới.
- Trả `200` nếu hợp lệ, `400` nếu token sai, hết hạn hoặc đã dùng.

### POST `/auth/reset-password`

- Quyền: Public.
- Công dụng: đặt mật khẩu mới bằng token nhận trong email.
- Token chỉ dùng một lần. Sau khi thành công, mọi token reset còn lại và JWT được cấp trước thời điểm đổi mật khẩu đều mất hiệu lực.

```json
{
  "token": "token-from-email",
  "newPassword": "NewPassword@123",
  "confirmPassword": "NewPassword@123"
}
```

### POST `/auth/teacher/register`

- Quyền: Public
- Công dụng: giáo viên tự gửi đăng ký tài khoản.
- Trạng thái ban đầu: `INACTIVE`; chưa thể đăng nhập cho tới khi Admin đổi sang `ACTIVE` qua `PATCH /admin/users/{id}/status`.
- Áp dụng cùng quy tắc email, mật khẩu và số điện thoại như đăng ký học viên.

```json
{
  "username": "teacher01",
  "password": "Teacher@123",
  "fullName": "Nguyễn Văn B",
  "email": "teacher@example.com",
  "phoneNumber": "0900000001",
  "address": "TP. Hồ Chí Minh",
  "specialization": "Tiếng Nhật N5",
  "degree": "Cử nhân Ngôn ngữ Nhật",
  "experienceYears": 3
}
```

### GET `/auth/me`

- Quyền: Authenticated
- Công dụng: kiểm tra token và lấy thông tin người đang đăng nhập.
- Trả về: `UserResponse`.

### PUT `/auth/change-password`

- Quyền: Authenticated (`STUDENT`, `TEACHER`, `CONSULTANT`, `ADMIN`).
- Công dụng: đổi mật khẩu của chính tài khoản đang đăng nhập.
- Mật khẩu mới phải có 8-100 ký tự, gồm chữ thường, chữ số và ký tự đặc biệt; đồng thời phải khác mật khẩu hiện tại và khớp trường xác nhận.
- Sau khi thành công, frontend xóa phiên hiện tại và yêu cầu đăng nhập lại.

```json
{
  "currentPassword": "Current@123",
  "newPassword": "NewPassword@123",
  "confirmPassword": "NewPassword@123"
}
```

---

## 3. Khóa học public

### GET `/courses`

- Quyền: Public
- Công dụng: lấy các khóa học `ACTIVE + PUBLISHED`.

| Query | Mặc định | Mô tả |
|---|---:|---|
| `keyword` | rỗng | Tìm theo mã hoặc tên |
| `languageId` | rỗng | Lọc ngôn ngữ |
| `levelId` | rỗng | Lọc trình độ |
| `page` | `0` | Trang, bắt đầu từ 0 |
| `size` | `10` | Số phần tử |
| `sort` | `courseCode` | Trường sắp xếp |

- Trả về: `PageResponse<CourseResponse>`.

### GET `/courses/slug/{slug}`

- Quyền: Public
- Công dụng: lấy chi tiết khóa học `ACTIVE + PUBLISHED` theo slug, ví dụ `ngu-phap-minna-no-nihongo-n5`.
- Trả về: `CourseResponse`.

### GET `/courses/{id}/sections`

- Quyền: Public
- Công dụng: lấy danh sách section của một khóa học đang xuất bản; chưa tải content.
- Trả về: `CourseSectionResponse[]`.

### GET `/sections/{id}/contents`

- Quyền HTTP: Public; có thể gửi Bearer Token.
- Công dụng: tải content khi người dùng mở một section.
- Quy tắc dữ liệu:
  - Course phải `ACTIVE + PUBLISHED`.
  - Course miễn phí: trả toàn bộ content `PUBLISHED`.
  - Course có phí, khách hoặc người chưa mua: chỉ trả content `PUBLISHED` có `preview = true`.
  - Student có enrollment `CONFIRMED + PAID`: trả toàn bộ content `PUBLISHED`.
- Trả về: `CourseContentResponse[]`.

---

## 4. Ngôn ngữ, trình độ và phòng học public

### GET `/languages`

- Quyền: Public
- Công dụng: lấy ngôn ngữ `ACTIVE`.
- Trả về: `LanguageResponse[]`.

### GET `/languages/{id}`

- Quyền: Public
- Công dụng: lấy một ngôn ngữ `ACTIVE`.

### GET `/languages/{id}/levels`

- Quyền: Public
- Công dụng: lấy các trình độ `ACTIVE` thuộc ngôn ngữ.

### GET `/levels`

- Quyền: Public
- Công dụng: lấy toàn bộ trình độ `ACTIVE`.
- Muốn lấy trình độ theo ngôn ngữ, dùng `GET /languages/{id}/levels`.

### GET `/levels/{id}`

- Quyền: Public
- Công dụng: lấy một trình độ `ACTIVE`.

### GET `/rooms`

- Quyền: Public
- Công dụng: lấy danh sách phòng học.

### GET `/rooms/{id}`

- Quyền: Public
- Công dụng: lấy chi tiết phòng học.

> Public chỉ được đọc thông tin phòng phục vụ lịch học. Tạo, sửa và xóa phòng chỉ sử dụng nhóm `/admin/rooms`.

---

## 5. Lớp học public

### GET `/classes`

- Quyền: Public
- Công dụng: tìm các lớp có trạng thái `OPEN`.

| Query | Mặc định | Mô tả |
|---|---:|---|
| `keyword` | rỗng | Tìm mã hoặc tên lớp |
| `courseId` | rỗng | Lọc khóa học |
| `levelId` | rỗng | Lọc trình độ |
| `date` | rỗng | Ngày dạng `yyyy-MM-dd` |
| `page` | `0` | Trang, bắt đầu từ 0 |
| `size` | `10` | Số phần tử |
| `sort` | `startDate` | Trường sắp xếp |
| `direction` | `asc` | `asc` hoặc `desc` |

- Trả về: `PageResponse<CourseClassResponse>`.

### GET `/classes/{id}`

- Quyền: Public
- Công dụng: lấy chi tiết lớp đang mở.

### GET `/classes/{classId}/schedules`

- Quyền hiện tại: Public.
- Công dụng: lấy lịch học cố định của lớp gồm thứ, giờ, hình thức và phòng học. Với Public và tài khoản không phải Admin, `meetingUrl` được che (`null`). Student/Teacher lấy link học từ API lịch/buổi học đã xác thực của mình.
- Trả về: `ClassScheduleResponse[]`.

---

### GET `/teachers`

- Quyền: Public.
- Công dụng: lấy danh sách giảng viên có tài khoản `ACTIVE` để giới thiệu trên trang chủ.
- Trả về: `TeacherOptionResponse[]`, gồm `id`, `teacherCode`, `fullName`, `specialization` và `degree`.
- Không trả email, số điện thoại hoặc thông tin đăng nhập của giảng viên.

---

## 6. API dành cho Student

### GET `/students/me/profile`

- Quyền: STUDENT.
- Công dụng: lấy thông tin tài khoản và hồ sơ Student đang đăng nhập, gồm mã học viên, họ tên, email, số điện thoại, địa chỉ, ngày sinh, giới tính và ảnh đại diện.
- Trả về: `StudentProfileResponse`.

### PUT `/students/me/profile`

- Quyền: STUDENT.
- Công dụng: cập nhật họ tên, số điện thoại, địa chỉ, ngày sinh, giới tính và URL ảnh đại diện.
- Không cho sửa email, username, mã học viên, vai trò hoặc trạng thái tài khoản.

```json
{
  "fullName": "Nguyễn Văn An",
  "phoneNumber": "0901234567",
  "address": "TP. Hồ Chí Minh",
  "dateOfBirth": "2002-05-20",
  "gender": "MALE",
  "avatar": "https://example.com/avatar.jpg"
}
```

### POST `/enrollments`

- Quyền: STUDENT
- Công dụng: học viên hiện tại đăng ký một lớp.
- Có thể đăng ký lại cùng lớp nếu lần trước có `enrollmentStatus = CANCELLED` và lớp vẫn đáp ứng điều kiện đăng ký. API tạo enrollment mới với ID/hạn thanh toán mới, giữ lịch sử cũ; chỉ các bản `PENDING` hoặc `CONFIRMED` mới chặn trùng. Quy tắc này cũng áp dụng khi nhân viên đăng ký hộ và kiểm tra trùng lớp đích khi chuyển lớp.

```json
{
  "courseClassId": 1
}
```

- Khi tạo khóa học có phí: `enrollmentStatus = CONFIRMED`, `paymentStatus = PENDING`, giữ chỗ ngay trong 48 giờ.
- Khóa học miễn phí được tạo với `CONFIRMED + PAID` và kích hoạt ngay.
- Trả về HTTP `201` và `EnrollmentResponse`.

### GET `/students/me/enrollments`

- Quyền: STUDENT
- Công dụng: lấy lịch sử đăng ký của học viên hiện tại.
- Trả về: `EnrollmentSummaryResponse[]`.

### GET `/students/me/courses`

- Quyền: STUDENT
- Công dụng: trang “Khóa học của tôi”.
- Chỉ trả khóa học:
  - Enrollment `CONFIRMED`.
  - Payment `PAID`.
  - Course `ACTIVE + PUBLISHED`.
- Trả về: `CourseResponse[]`.

### GET `/students/me/classes`

- Quyền: STUDENT
- Công dụng: lấy các lớp học đã được kích hoạt của học viên hiện tại.
- Điều kiện: enrollment `CONFIRMED`, payment `PAID`, lớp không `CANCELLED`, khóa học `ACTIVE + PUBLISHED`.
- Trả về: `CourseClassResponse[]`, sắp xếp theo ngày bắt đầu mới nhất.
- Mỗi lớp có sẵn trường `schedules`; frontend không cần gọi lịch riêng cho từng lớp.

### GET `/students/me/lessons`

- Quyền: STUDENT.
- Công dụng: lấy toàn bộ buổi học thuộc các enrollment `CONFIRMED + PAID` của học viên trong một request.
- Không trả lesson của lớp `CANCELLED`.
- Trả về: `LessonResponse[]`, sắp xếp theo ngày và giờ học.
- Được dùng tại “Lớp học của tôi” và “Kết quả điểm danh” để tránh N request `/classes/{classId}/lessons`.

### GET `/students/me/schedules`

- Quyền: STUDENT
- Công dụng: lấy thời khóa biểu hàng tuần của các lớp đã được kích hoạt.
- Điều kiện quyền giống `/students/me/classes`.
- Trả về: `ClassScheduleResponse[]`, sắp xếp theo thứ và giờ bắt đầu.
- Giữ lại để tương thích với client cũ và trường hợp chỉ cần thời khóa biểu; giao diện hiện tại đọc lịch đã gộp trong `/students/me/classes`.

### POST `/enrollments/{id}/cancel-request`

- Quyền: STUDENT
- Công dụng: hủy enrollment thuộc chính học viên đang đăng nhập.

```json
{
  "cancellationReason": "Không thể tiếp tục tham gia lớp"
}
```

Chỉ hủy trước ngày khai giảng và khi chưa phát sinh thanh toán.

### POST `/payments`

- Quyền: STUDENT; chỉ thanh toán enrollment thuộc chính tài khoản hiện tại.
- Enrollment được giữ chỗ ngay khi đăng ký: `enrollmentStatus = CONFIRMED`, `paymentStatus = PENDING`.
- Phải thanh toán trước `paymentDeadline` (48 giờ từ lúc đăng ký); quá hạn hệ thống tự chuyển thành `CANCELLED + CANCELLED` và trả chỗ cho lớp.
- Phương thức: `MOMO` hoặc `ZALOPAY`.
- Hệ thống chỉ hỗ trợ thanh toán online qua hai ví này; không nhận tiền mặt, chuyển khoản ngân hàng hoặc thẻ trực tiếp trong bảng `payment`.
- Hệ thống tạo giao dịch `PENDING`, ký request ở backend và trả `paymentUrl` để frontend chuyển trang.

```json
{
  "enrollmentId": 15,
  "method": "MOMO"
}
```

### GET `/students/me/payments`

- Quyền: STUDENT.
- Trả lịch sử giao dịch của Student hiện tại, không trả secret hoặc dữ liệu của tài khoản khác.

### POST `/enrollments/{id}/payments`

- Quyền: STUDENT sở hữu enrollment.
- Tác dụng giống `POST /payments`, nhưng enrollment được xác định trên URL.

```json
{
  "method": "MOMO"
}
```

### GET `/enrollments/{id}/payments`

- Quyền: Student sở hữu enrollment hoặc ADMIN/CONSULTANT.
- Trả toàn bộ các lần thử thanh toán, gồm cả `PENDING`, `PAID`, `FAILED` và `CANCELLED`.

### GET `/payments/{transactionCode}`

- Quyền: Student sở hữu giao dịch hoặc ADMIN/CONSULTANT.
- Tra cứu trạng thái một giao dịch theo mã duy nhất.

### POST `/staff/enrollments/{id}/refunds`

- Quyền: ADMIN/CONSULTANT.
- Tạo refund `PENDING` và gửi yêu cầu hoàn tiền sang đúng cổng của payment gốc (`MOMO` hoặc `ZALOPAY`).
- `amount` có thể để `null` để hoàn toàn bộ số tiền thực thu còn lại.
- `idempotencyKey` bắt buộc và duy nhất, giúp việc gửi lại cùng một request không tạo hai lần hoàn tiền.
- Không cho tổng tiền hoàn vượt tổng payment `PAID`.
- Không cho tạo yêu cầu mới khi đang có refund `PENDING`.
- Chỉ khi cổng xác nhận `COMPLETED`: nếu hoàn hết thì enrollment chuyển `CANCELLED`, payment status chuyển `REFUNDED` và quyền học bị thu hồi.
- Nếu cổng từ chối hoặc lỗi, refund chuyển `FAILED`; enrollment vẫn giữ nguyên.
- Nếu timeout/mất kết nối và chưa biết cổng đã nhận hay chưa, refund giữ `PENDING` để query lại, tránh gửi trùng giao dịch hoàn tiền.

```json
{
  "amount": null,
  "reason": "Học viên và trung tâm đã thống nhất hoàn học phí",
  "idempotencyKey": "refund-enrollment-15-20260906"
}
```

### GET `/enrollments/{id}/refunds`

- Quyền: Student sở hữu enrollment hoặc ADMIN/CONSULTANT.
- Trả lịch sử hoàn tiền, người xử lý, lý do và thời điểm hoàn tất.

### GET `/staff/refunds?status={status}`

- Quyền: ADMIN/CONSULTANT.
- Danh sách toàn bộ yêu cầu hoàn tiền; có thể lọc `PENDING`, `COMPLETED`, `FAILED`, `CANCELLED`.

### POST `/staff/refunds/{id}/refresh`

- Quyền: ADMIN/CONSULTANT.
- Truy vấn lại trạng thái refund `PENDING` từ MoMo/ZaloPay.
- ZaloPay xử lý refund bất đồng bộ nên cần API này để đối soát đến trạng thái cuối.

### GET `/enrollments/{id}/invoice`

- Quyền: Student sở hữu enrollment hoặc ADMIN/CONSULTANT.
- Trả dữ liệu hóa đơn dạng JSON gồm học viên, khóa/lớp, học phí, tổng đã thu, tổng đã hoàn, thực thu và toàn bộ payment/refund.
- Đây là dữ liệu nguồn JSON để hiển thị hoặc đối soát hóa đơn.

### GET `/enrollments/{id}/invoice.pdf?download={boolean}`

- Quyền: Student sở hữu enrollment hoặc ADMIN/CONSULTANT.
- Trả trực tiếp nội dung `application/pdf`.
- `download=false` (mặc định): trả `Content-Disposition: inline` để xem trước trên trình duyệt.
- `download=true`: trả `Content-Disposition: attachment` để tải file xuống.
- PDF gồm thông tin học viên, khóa/lớp, học phí, tổng đã thu, đã hoàn, thực thu, trạng thái và lịch sử payment/refund.
- PDF được tạo trực tiếp bằng PDFBox và nhúng font Unicode để hiển thị tiếng Việt.
- Giao diện lịch sử đăng ký và thanh toán của Student có nút **Xem hóa đơn** và **Tải hóa đơn** đối với đăng ký `PAID` hoặc `REFUNDED`.
- Font tiếng Việt Noto Sans được đóng gói trong backend; `INVOICE_PDF_FONT_PATH` chỉ dùng khi cần ghi đè bằng font riêng.

### GET `/enrollments/{id}/invoice.html?download={boolean}`

Bổ sung ngày 21/09/2026.

- Quyền giống hóa đơn PDF: chủ enrollment hoặc ADMIN/CONSULTANT; cần JWT.
- Trả HTML UTF-8 (`text/html;charset=UTF-8`), gồm thông tin học viên, khóa/lớp, số tiền và lịch sử payment/refund.
- `download=false` mặc định trả inline; `download=true` trả attachment, tên `invoice-enrollment-{id}.html`.
- Trả `Cache-Control: no-store`; escape dữ liệu động và cấm script bằng Content Security Policy.
- Chưa có nút tải HTML trên frontend; endpoint PDF hiện tại giữ nguyên.

### Thông báo sau thanh toán

- Callback thành công phát event sau khi transaction thanh toán commit.
- Học viên nhận thông báo loại `PAYMENT` qua API thông báo hiện có, kể cả khi cấu hình email bị tắt.
- Mỗi giao dịch/người dùng chỉ lưu một thông báo nhờ `dedup_key`; nhận lại event không đặt lại trạng thái đã đọc.
- Ghi thông báo dùng transaction riêng; lỗi thông báo không hoàn tác khoản thanh toán đã commit.
- Event nội bộ chưa có Outbox/retry bền vững khi process dừng.

### POST `/payments/momo/ipn`

- Public callback dành cho MoMo sandbox.
- Backend xác minh HMAC-SHA256, mã giao dịch và số tiền trước khi cập nhật payment và payment status của enrollment sang `PAID`.

### POST `/payments/zalopay/callback`

- Public callback dành cho ZaloPay sandbox.
- Backend xác minh MAC bằng `ZALOPAY_KEY2`, mã giao dịch và số tiền trước khi cập nhật payment và payment status của enrollment sang `PAID`.

---

## 7. API dành cho Teacher

### GET `/teachers/me/profile`

- Quyền: TEACHER.
- Công dụng: lấy tài khoản và hồ sơ chuyên môn của giảng viên đang đăng nhập.
- Trả về: mã giảng viên, username, họ tên, email, điện thoại, địa chỉ, chuyên môn, bằng cấp, số năm kinh nghiệm và trạng thái.

### PUT `/teachers/me/profile`

- Quyền: TEACHER.
- Công dụng: cập nhật họ tên, điện thoại, địa chỉ và thông tin chuyên môn của chính giảng viên.
- Không cho sửa email, username, mã giảng viên, vai trò hoặc trạng thái tài khoản.

```json
{
  "fullName": "Lê Hoàng Nam",
  "phoneNumber": "0902000002",
  "address": "Thành phố Hồ Chí Minh",
  "specialization": "Japanese language and JLPT",
  "degree": "Bachelor of Japanese Studies",
  "experienceYears": 5
}
```

### GET `/teachers/me/classes`

- Quyền: TEACHER
- Công dụng: lấy các lớp được phân công cho giáo viên hiện tại.
- Trả về: `CourseClassResponse[]`.

### GET `/teachers/me/courses`

- Quyền: TEACHER
- Công dụng: lấy danh sách khóa học không trùng lặp từ các lớp được phân công cho giáo viên hiện tại.
- Trả về: `CourseResponse[]`.

### GET `/classes/{classId}/enrollments`

- Quyền: ADMIN, CONSULTANT, TEACHER
- Teacher chỉ xem được lớp mình phụ trách.
- Trả về: `EnrollmentSummaryResponse[]`.

### GET `/classes/{classId}/lessons`

- Quyền HTTP: Authenticated.
- Quyền nghiệp vụ: ADMIN/CONSULTANT, giáo viên phụ trách hoặc Student có enrollment `CONFIRMED + PAID` đúng lớp.
- Trả về: `LessonResponse[]`.

### PUT `/lessons/{id}`

- Quyền: ADMIN, TEACHER
- Teacher chỉ sửa buổi học thuộc lớp mình phụ trách.
- Từ chối sửa nội dung khi buổi học ở trạng thái `COMPLETED` hoặc `CANCELLED`.
- Link học trực tuyến được lấy từ lịch học cố định (`classschedule`), không lưu riêng trên từng lesson.

```json
{
  "topic": "Ngữ pháp bài 1"
}
```

### GET `/lessons/{id}/attendance`

- Quyền: TEACHER phụ trách lớp chứa buổi học.
- Trả bảng điểm danh gồm toàn bộ Student có enrollment `CONFIRMED + PAID`; học viên chưa được điểm danh có `attendanceId` và `status` bằng `null`.

### PUT `/lessons/{id}/attendance`

- Quyền: TEACHER phụ trách lớp chứa buổi học.
- Lưu hoặc cập nhật nhiều bản ghi trong một transaction. Request bị từ chối toàn bộ nếu trùng `studentId`, có Student không thuộc lớp, buổi học bị hủy hoặc vi phạm thời gian điểm danh.
- Có thể tạo mới, bổ sung học viên bị sót hoặc cập nhật điểm danh từ sau thời gian bắt đầu buổi học đến hết 7 ngày sau ngày học; có thể đổi thời hạn bằng cấu hình `attendance.edit-window-days`.
- Lesson ban đầu ở trạng thái `SCHEDULED`. Sau thời gian kết thúc, tác vụ nền tự chuyển Lesson sang `COMPLETED`; trạng thái này không ngăn việc sửa điểm danh trong thời hạn cho phép.

```json
{
  "attendances": [
    { "studentId": 1, "status": "PRESENT", "note": null },
    { "studentId": 2, "status": "LATE", "note": "Đến muộn 10 phút" }
  ]
}
```

### PATCH `/attendance/{id}`

- Quyền: TEACHER phụ trách lớp chứa bản ghi.
- Sửa trạng thái và ghi chú của một bản ghi trong thời hạn cho phép.

```json
{
  "status": "EXCUSED",
  "note": "Có giấy xin phép"
}
```

### GET `/classes/{id}/attendance-summary`

- Quyền: TEACHER phụ trách lớp.
- `totalLessons`: tổng số buổi không bị hủy; `completedLessons`: số buổi đã hoàn thành.
- Trả số lần `PRESENT`, `ABSENT`, `LATE`, `EXCUSED` của từng học viên; `attendanceRate` tính `PRESENT + LATE` trên tổng số bản ghi đã điểm danh.

### GET `/students/me/attendance`

- Quyền: STUDENT.
- Trả lịch sử điểm danh của chính học viên hiện tại, mới nhất trước.
- Student không thể truyền student ID khác để xem dữ liệu người khác.

---

## 8. Quản lý enrollment — Staff

> Các API hiện đã được tích hợp vào màn hình Admin `/admin/enrollments`. Màn hình làm việc theo từng lớp vì backend chưa có API phân trang toàn bộ enrollment.

### POST `/staff/enrollments`

- Quyền: ADMIN, CONSULTANT
- Công dụng: nhân viên xếp lớp cho học viên.

```json
{
  "courseClassId": 1,
  "studentEmail": "student1@languagecenter.local"
}
```

Staff đăng ký giúp cũng giữ chỗ ngay với `CONFIRMED + PENDING`; không cần bước xác nhận thủ công. Khóa học miễn phí được kích hoạt ngay. Khóa học có phí phải thanh toán trong 48 giờ.

### PATCH `/staff/enrollments/{id}/status`

- Quyền: ADMIN, CONSULTANT

```json
{
  "status": "CONFIRMED"
}
```

`status`: `PENDING`, `CONFIRMED`, `CANCELLED`.

### Chuyển lớp qua phiếu

Học viên có quyền `REQUEST_CREATE` và đăng ký `CONFIRMED + PAID` có thể chọn lớp khác cùng khóa trước giờ khai giảng của cả hai lớp. Phiếu không giữ chỗ. Số tiền đã thanh toán được giữ nguyên.

1. `GET /students/me/enrollments/{eid}/transfer-options` trả về các lớp hợp lệ với mã, tên, ngày khai giảng và lịch học.
2. `POST /students/me/enrollments/{eid}/transfer-requests` nhận `{"targetCourseClassId":2,"reason":"Đổi giờ"}`. Lý do tối đa 500 ký tự. Gửi lại cùng lớp khi đang chờ sẽ nhận lại mã phiếu. Muốn chọn lớp khác, học viên phải rút phiếu cũ.
3. `GET /students/me/requests/{id}` hoặc `GET /staff/requests/{id}` trả về chi tiết và `revision`. Học viên rút phiếu bằng `POST /students/me/requests/{id}/withdraw` với `{"version":0}`.
4. Nhân viên có quyền `TRANSFER_DECIDE` gửi `POST /staff/requests/{id}/decision` với `{"version":0,"decision":"APPROVE"}` hoặc `{"version":0,"decision":"REJECT","reason":"Lớp đã đầy"}`. Dùng giá trị `revision` mới nhất cho `version`. Duyệt thành công chuyển lớp ngay và đóng phiếu với trạng thái `COMPLETED`. Từ chối bắt buộc ghi lý do và trả trạng thái `REJECTED`. Học viên nhận thông báo trong hệ thống.

Mốc khai giảng là giờ bắt đầu sớm nhất có lịch trong ngày khai giảng, theo múi giờ ứng dụng. Nếu ngày đó không có lịch, dùng 00:00. Phiếu cũ thiếu lớp đích cần được rút và gửi lại.

Hệ thống kiểm tra phiếu chờ mỗi phút. Khi đăng ký mất hiệu lực, lớp đã khai giảng hoặc đóng, phiếu chuyển sang `EXPIRED` và lưu lý do. Nếu lớp chỉ tạm hết chỗ, phiếu vẫn chờ và học viên có thể rút. Tác vụ thông báo chạy mỗi 15 giây, đọc quyết định đã lưu và thử lại các thông báo còn thiếu theo mã phiếu.

API chuyển trực tiếp `POST /staff/enrollments/{id}/transfer` đã bị khóa (403).

---

## 9. Quản lý lịch học và buổi học

### POST `/classes/{classId}/schedules`

- Quyền: ADMIN, CONSULTANT
- HTTP thành công: `201`.

```json
{
  "roomId": 1,
  "dayOfWeek": 2,
  "startTime": "18:00",
  "endTime": "20:00",
  "deliveryMode": "IN_PERSON",
  "meetingUrl": null
}
```

- `dayOfWeek`: từ `1` đến `7`.
- `deliveryMode`: `IN_PERSON` hoặc `ONLINE`.
- `IN_PERSON` bắt buộc có `roomId` và không có `meetingUrl`.
- `ONLINE` bắt buộc có `meetingUrl` và không có `roomId`.

### PUT `/schedules/{id}`

- Quyền: ADMIN, CONSULTANT
- Request: giống API tạo schedule.

### DELETE `/schedules/{id}`

- Quyền: ADMIN, CONSULTANT
- Không thể xóa lịch đã sinh buổi học.

### POST `/classes/{classId}/lessons/generate`

- Quyền: ADMIN, CONSULTANT hoặc TEACHER đang phụ trách đúng lớp.
- Công dụng: sinh danh sách buổi học từ schedule và tổng số buổi của khóa học.
- Teacher chỉ được sinh từ ngày khai giảng trở đi; Admin/Consultant vẫn có thể sinh sớm khi cần vận hành.
- HTTP thành công: `201`.

### PATCH `/lessons/{id}/reschedule`

- Quyền: ADMIN, CONSULTANT

```json
{
  "lessonDate": "2026-09-20",
  "reason": "Giáo viên xin nghỉ và trung tâm bố trí lịch học bù"
}
```

- Không được dời lesson `COMPLETED` hoặc `CANCELLED`; buổi học phải chưa đến giờ bắt đầu và chưa có điểm danh.
- Ngày mới phải khác ngày hiện tại, chưa diễn ra và nằm trong khoảng ngày của lớp.
- Backend kiểm tra trùng lesson, phòng học và giáo viên tại ngày mới.
- Chỉ ADMIN được phép dời lịch; hệ thống lưu ngày ban đầu, lý do và thời điểm dời.
- TODO Notification: sau khi module thông báo hoàn thiện, gửi lịch mới cho Teacher và các Student của lớp sau khi transaction commit thành công.

### PATCH `/lessons/{id}/cancel`

- Quyền: ADMIN, CONSULTANT
- Công dụng: chuyển trạng thái buổi học thành `CANCELLED`.

---

## 10. Admin — Người dùng và giáo viên

### GET `/admin/teachers`

- Quyền: ADMIN
- Công dụng: lấy danh sách giáo viên đang hoạt động để chọn khi phân công.
- Trả về: `TeacherOptionResponse[]`.

### GET `/admin/users`

- Quyền: ADMIN

| Query | Mặc định |
|---|---:|
| `keyword` | rỗng |
| `roleCode` | rỗng |
| `status` | rỗng |
| `page` | `0` |
| `size` | `10` |
| `sort` | `createdAt` |
| `direction` | `desc` |

- Trả về: `PageResponse<UserResponse>`.

### GET `/admin/users/{id}`

- Quyền: ADMIN
- Trả về: `UserResponse`.

### PATCH `/admin/users/{id}/status`

- Quyền: ADMIN

```json
{
  "status": "ACTIVE"
}
```

`status`: `ACTIVE`, `INACTIVE`, `LOCKED`.

---

## 11. Admin — Khóa học

### GET `/admin/courses`

- Quyền: ADMIN
- Query: `keyword`, `languageId`, `levelId`, `status`, `page=0`, `size=10`, `sort=courseCode`.
- Trả về: `PageResponse<CourseResponse>` gồm cả khóa nháp/chưa hoạt động theo bộ lọc.

### GET `/admin/courses/{id}`

- Quyền: ADMIN
- Trả về: `CourseResponse`.

### POST `/admin/courses`

- Quyền: ADMIN
- HTTP thành công: `201`.
- Request: `CourseRequest` ở phần schema.

### PUT `/admin/courses/{id}`

- Quyền: ADMIN
- Request: `CourseRequest`.

### DELETE `/admin/courses/{id}`

- Quyền: ADMIN
- Không thể xóa khóa học đã có lớp.

---

## 12. Admin/Consultant — Lớp học

### GET `/admin/classes`

- Quyền: ADMIN, CONSULTANT
- Query: `keyword`, `courseId`, `levelId`, `status`, `page=0`, `size=10`, `sort=startDate`, `direction=asc`.
- Trả về: `PageResponse<CourseClassResponse>`.

### POST `/admin/classes`

- Quyền: ADMIN, CONSULTANT
- HTTP thành công: `201`.
- Request: `CourseClassRequest` ở phần schema.

### GET `/admin/classes/{id}`

- Quyền: ADMIN, CONSULTANT.
- Trả về chi tiết lớp kể cả khi lớp chưa mở hoặc khóa học chưa xuất bản.

### PUT `/admin/classes/{id}`

- Quyền: ADMIN, CONSULTANT
- Request: `CourseClassRequest`.

### DELETE `/admin/classes/{id}`

- Quyền: chỉ ADMIN.
- Chỉ xóa lớp ở trạng thái `DRAFT` và chưa có bất kỳ lịch sử đăng ký nào.

### PATCH `/admin/classes/{id}/teacher`

- Quyền: ADMIN, CONSULTANT

```json
{
  "teacherId": 1
}
```

### PATCH `/admin/classes/{id}/status`

- Quyền: chỉ ADMIN

```json
{
  "status": "OPEN"
}
```

`status`: `DRAFT`, `OPEN`, `FULL`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`.

---

## 13. Admin — Ngôn ngữ

### GET `/admin/languages`

- Quyền: ADMIN
- Query tùy chọn: `status`.

### GET `/admin/languages/{id}`

- Quyền: ADMIN

### POST `/admin/languages`

- Quyền: ADMIN
- Request: `LanguageRequest`.
- HTTP thành công: `201`.

### PUT `/admin/languages/{id}`

- Quyền: ADMIN
- Request: `LanguageRequest`.

### PATCH `/admin/languages/{id}/status`

- Quyền: ADMIN
- Body: `{ "status": "ACTIVE" }`.

### DELETE `/admin/languages/{id}`

- Quyền: ADMIN
- Không thể xóa ngôn ngữ đã có trình độ.

---

## 14. Admin — Trình độ

### GET `/admin/levels`

- Quyền: ADMIN
- Query tùy chọn: `languageId`, `status`.

### GET `/admin/levels/{id}`

- Quyền: ADMIN

### POST `/admin/levels`

- Quyền: ADMIN
- Request: `LevelRequest`.
- HTTP thành công: `201`.

### PUT `/admin/levels/{id}`

- Quyền: ADMIN
- Request: `LevelRequest`.

### PATCH `/admin/levels/{id}/status`

- Quyền: ADMIN
- Body: `{ "status": "ACTIVE" }`.

### DELETE `/admin/levels/{id}`

- Quyền: ADMIN
- Không thể xóa trình độ đã có khóa học.

---

## 15. Admin — Phòng học

### GET `/admin/rooms`

- Quyền: ADMIN
- Query tùy chọn: `status`.

### GET `/admin/rooms/{id}`

- Quyền: ADMIN

### POST `/admin/rooms`

- Quyền: ADMIN
- Request: `RoomRequest`.
- HTTP thành công: `201`.

### PUT `/admin/rooms/{id}`

- Quyền: ADMIN
- Request: `RoomRequest`.

### DELETE `/admin/rooms/{id}`

- Quyền: ADMIN
- Không thể xóa phòng đã có lịch học.

---

## 16. Request schema dùng chung

### `CourseRequest`

```json
{
  "courseCode": "JA-N5-01",
  "courseName": "Ngữ pháp tiếng Nhật N5",
  "slug": "ngu-phap-tieng-nhat-n5",
  "shortDescription": "Mô tả ngắn",
  "description": "Mô tả chi tiết",
  "thumbnailUrl": "https://example.com/thumbnail.jpg",
  "bannerUrl": "https://example.com/banner.jpg",
  "targetAudience": "Người mới học",
  "prerequisites": "Biết Hiragana và Katakana",
  "learningOutcomes": "Nắm vững ngữ pháp N5",
  "syllabusSummary": "25 bài học",
  "certificateInfo": "Chứng nhận hoàn thành",
  "tuitionFee": 1200000,
  "totalSessions": 25,
  "durationHours": 50,
  "levelId": 1,
  "status": "ACTIVE",
  "publicationStatus": "PUBLISHED",
  "featured": true
}
```

- `status`: `ACTIVE`, `INACTIVE`.
- `publicationStatus`: `DRAFT`, `PUBLISHED`, `ARCHIVED`.
- `slug`: chữ thường, số và dấu gạch ngang.

### `CourseClassRequest`

```json
{
  "classCode": "JA-N5-K01",
  "className": "Lớp N5 buổi tối",
  "startDate": "2026-10-01",
  "endDate": "2027-01-31",
  "maxStudents": 20,
  "appliedTuitionFee": 1200000,
  "courseId": 1,
  "teacherId": 1
}
```

### `LanguageRequest`

```json
{
  "languageCode": "JA",
  "languageName": "Tiếng Nhật",
  "description": "Chương trình tiếng Nhật",
  "status": "ACTIVE"
}
```

### `LevelRequest`

```json
{
  "languageId": 1,
  "levelCode": "N5",
  "levelName": "Sơ cấp N5",
  "description": "Trình độ nhập môn",
  "displayOrder": 1,
  "status": "ACTIVE"
}
```

### `RoomRequest`

```json
{
  "roomCode": "P101",
  "roomName": "Phòng 101",
  "capacity": 25,
  "location": "Tầng 1",
  "status": "ACTIVE"
}
```

`status`: `ACTIVE`, `MAINTENANCE`, `INACTIVE`.

---

## 17. Các response model chính

- `UserResponse`: `id`, `username`, `fullName`, `email`, `phoneNumber`, `address`, `roleName`, `roleCode`, `status`, `createdAt`, `updatedAt`.
- `CourseResponse`: thông tin khóa học, URL ảnh, học phí, trạng thái, trình độ, ngôn ngữ và thời gian tạo/cập nhật.
- `CourseSectionResponse`: `id`, `title`, `description`, `displayOrder`.
- `CourseContentResponse`: `id`, `title`, `summary`, `contentHtml`, `audioUrl`, `videoUrl`, `documentUrl`, `contentType`, `displayOrder`, `preview`.
- `CourseClassResponse`: thông tin lớp, số chỗ đã đăng ký/còn lại, khóa học và giáo viên.
- `ClassScheduleResponse`: lớp, thứ, giờ học, hình thức, `roomCode`, `roomName`, `roomLocation` hoặc `meetingUrl`.
- `LessonResponse`: ngày/giờ học, chủ đề, trạng thái, hình thức, phòng hoặc meeting URL.
- `EnrollmentResponse`: thông tin đầy đủ enrollment, học viên, lớp và khóa học.
- `EnrollmentSummaryResponse`: thông tin tóm tắt enrollment dùng cho danh sách.

## 18. Lưu ý hiện trạng

- Backend dùng session stateless; server không lưu phiên đăng nhập, frontend giữ JWT trong `localStorage`.
- Một Bearer Token sai hoặc hết hạn gửi vào cả API Public cũng bị `JwtFilter` trả `401`; khi gọi với tư cách khách, không gửi header Authorization.
- Staff có thể đăng ký giúp, hủy, chuyển lớp hoặc hoàn tiền. `PAID` chỉ được cập nhật sau callback MoMo/ZaloPay có chữ ký hợp lệ.
- API CRUD cho `course_section` và `course_content` chưa có; hiện backend mới cung cấp API đọc public cho curriculum.
- Student và Teacher đã có API cùng giao diện đọc/cập nhật hồ sơ riêng.

## 19. Dashboard và báo cáo Admin

Các endpoint yêu cầu quyền `ADMIN`, riêng báo cáo lớp sắp khai giảng cho phép thêm `CONSULTANT`:

| Method | Endpoint | Tham số | Dữ liệu trả về |
|---|---|---|---|
| GET | `/api/admin/dashboard/summary` | Không | Tổng quan học viên, giảng viên, khóa học, lớp, đăng ký và doanh thu |
| GET | `/api/admin/reports/revenue` | `from`, `to` | Doanh thu gộp, tiền hoàn và doanh thu thuần theo tháng |
| GET | `/api/admin/reports/enrollments` | `from`, `to` | Tổng đăng ký, xác nhận, thanh toán và hủy theo tháng |
| GET | `/api/admin/reports/popular-courses` | `from`, `to`, `limit` | Khóa học phổ biến, số đăng ký và doanh thu |
| GET | `/api/admin/reports/teacher-load` | `from`, `to` | Số lớp và lesson của từng giảng viên trong kỳ |
| GET | `/api/admin/reports/upcoming-classes` | `from`, `to` | Lớp sắp khai giảng và số chỗ còn lại |

Quy tắc: `from <= to`, tối đa 366 ngày; doanh thu chỉ cộng payment `PAID` và trừ refund `COMPLETED`. Các giao dịch chưa thành công không được tính. Mốc ngày dùng `app.time-zone`, mặc định `Asia/Ho_Chi_Minh`.

### Nhật ký hệ thống

`GET /api/admin/system-logs` dành riêng cho Admin. Hỗ trợ `level` (`WARN`, `ERROR`), `eventType`, `requestId`, `from`, `to`, `page` và `size`. Hệ thống gắn header `X-Request-ID` vào response và chỉ lưu metadata của request thất bại; không lưu token, password, header hoặc request body.

### Quản lý giáo trình Admin

Admin quản lý section qua `/api/admin/courses/{courseId}/sections`, `/api/admin/sections/{id}` và `/api/admin/sections/reorder`; quản lý content qua `/api/admin/sections/{sectionId}/contents`, `/api/admin/contents/{id}`, `/api/admin/contents/{id}/publication-status` và `/api/admin/contents/reorder`. Payload reorder có dạng `{ "ids": [3, 1, 2] }` và phải chứa đầy đủ, không trùng ID, thuộc cùng một khóa học hoặc section. Content mới luôn bắt đầu ở trạng thái `DRAFT`.
# Realtime chat

## Khởi tạo phiên Firebase Chat

```http
POST /api/chat/firebase-token
Authorization: Bearer <jwt>
```

Chỉ hỗ trợ role `STUDENT` và `CONSULTANT`. API trả Firebase custom token cùng UID và Consultant được phân công. Dữ liệu tin nhắn được trao đổi trực tiếp với Firebase Realtime Database theo rules trong `firebase-database.rules.json`.
