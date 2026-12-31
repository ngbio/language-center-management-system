# Enrollment, payment and refund context

Đối chiếu ngày 2026-12-31 với mã nguồn tại `15fc3b5` và các thay đổi TK, PQ trong workspace.

## Thành phần chính

- Enrollment: `EnrollmentService` / `EnrollmentServiceImpl`, `EnrollmentRepository`, `Enrollment`.
- Payment: `PaymentService` / `PaymentServiceImpl`, `PaymentRepository`, `Payment`.
- Billing/refund: `BillingService` / `BillingServiceImpl`, `RefundRepository`, `Refund`.
- Invoice dùng `invoice/InvoiceExportService`, `HtmlInvoiceRenderer`, `PdfInvoiceRenderer` và các service xuất hóa đơn.
- Tạo và cập nhật đăng ký qua `EnrollmentFactory`, `EnrollmentLifecycle`, `policy/` và `validation/`. Phiếu chuyển lớp dùng `TransferDeskController` và `access/TransferDesk`.
- Security routes: `config/SecurityConfig.java`.
- Frontend endpoints: nhóm enrollment/payment/refund trong `frontend/src/configs/Apis.js`.

## Luồng enrollment và payment

```text
Student tự đăng ký hoặc Consultant xếp lớp
→ EnrollmentFactory.createConfirmed tạo đăng ký CONFIRMED, lấy phí áp dụng của lớp
→ phí bằng 0 thì PAID ngay, có phí thì PENDING với hạn thanh toán 48 giờ
→ khi học viên khởi tạo thanh toán mới có giao dịch MoMo/ZaloPay PENDING
→ gateway callback được backend xác minh
→ payment thành công
→ enrollment CONFIRMED + PAID
→ mở quyền truy cập lớp/nội dung
```

- `POST /api/enrollments` chỉ dành cho Student.
- Admin/Consultant thao tác qua `/api/staff/enrollments/**`.
- Dùng `POST /api/enrollments/{enrollmentId}/payments`. `POST /api/payments` đã đánh dấu deprecated. `enrollment.payment_status = PENDING` chưa cho biết đã có giao dịch tại cổng hay chưa.
- Khi đăng ký lại sau hủy, giữ lịch sử cũ. Kiểm tra `active_slot` và `EnrollmentPolicy.CAPACITY_RESERVED_STATUSES` trước khi thay đổi cách tính chỗ.
- Callback công khai `POST /api/payments/momo/ipn` và `POST /api/payments/zalopay/callback` đi qua các gateway trong `payment/`. Kiểm tra chữ ký, mã giao dịch, số tiền và xử lý lặp trước khi cập nhật trạng thái.
- Giao dịch thất bại vẫn có thể được lưu để đối soát; enrollment giữ trạng thái độc lập.
- Enrollment hết hạn được xử lý bởi `EnrollmentExpirationServiceImpl`.

## Luồng refund

```text
Admin/Consultant tạo yêu cầu
→ Refund PENDING với transaction/idempotency data
→ gọi gateway hoặc refresh trạng thái
→ COMPLETED: chỉ khi tổng hoàn thành công đủ tổng thu mới hủy enrollment và thu hồi quyền học
→ FAILED/PENDING: giữ dữ liệu để kiểm tra hoặc đối soát tiếp
```

- Staff routes: `/api/staff/refunds/**` và `/api/staff/enrollments/{id}/refunds`.
- Không thu hồi quyền trước khi gateway xác nhận hoàn tiền thành công.
- Hoàn một phần giữ nguyên trạng thái enrollment; hoàn đủ chuyển `REFUNDED + CANCELLED`.
- Tra `BillingServiceImpl` và `RefundGatewayRegistry` khi thêm cổng hoặc thay cách đối soát. Kiểm tra `REFUND_VIEW`, `REFUND_CREATE` và `REFUND_REFRESH` riêng cho từng thao tác.
- Mọi thao tác nhiều bảng phải nằm trong transaction và hỗ trợ retry/idempotency.

## Trạng thái

Các enum nằm trong package `enums`: `EnrollmentStatus`, `EnrollmentPaymentStatus`, `PaymentTransactionStatus`, `PaymentMethod`, `RefundStatus`. Luôn đọc enum và validation hiện tại trước khi thêm transition; không suy đoán trạng thái chỉ từ tên nút UI.

## Quy tắc nghiệp vụ cần giữ

- Frontend và Consultant không được tự đánh dấu `PAID`.
- Chỉ callback hợp lệ từ server mới xác nhận payment.
- Quyền nội dung trả phí yêu cầu enrollment `CONFIRMED + PAID`.
- Chuyển trực tiếp qua `POST /api/staff/enrollments/{id}/transfer` dùng `ENROLLMENT_TRANSFER`. `EnrollmentTransferPolicy` yêu cầu `CONFIRMED + PENDING` và cùng khóa học. Service khóa hai lớp theo thứ tự, kiểm tra lớp đích và đặt `amountDue` theo học phí lớp đích.
- Học viên gửi lý do qua `POST /api/students/me/enrollments/{eid}/transfer-requests`. Không nhận lớp đích. `TransferDesk.create` khóa đăng ký, kiểm tra chủ sở hữu, `CONFIRMED`, lớp nguồn `OPEN` hoặc `FULL` chưa khai giảng và hạn trả tiền nếu còn `PENDING`. Gửi lặp khi phiếu còn mở trả lại ID hiện có.
- Tra cứu qua `/api/students/me/requests` hoặc `/api/staff/requests`. Học viên rút bằng `POST /{id}/withdraw`, nhân viên sửa ghi chú nội bộ bằng `PATCH /{id}/note`, cả hai gửi `version`. Chat qua `GET|POST /{id}/messages`, dùng một trong hai mốc `before` hoặc `after` khi đọc.
- Gửi phiếu chỉ tạo trạng thái `PENDING`, rút chuyển sang `CANCELLED`. Duyệt, xếp lớp sau duyệt, kiểm tra cả hai lớp chưa khai giảng và thu thêm hoặc hoàn chênh lệch thuộc M1 chưa triển khai. Các mã `TRANSFER_DECIDE`, `TRANSFER_ASSIGN`, `TRANSFER_REFUND` mới có trong danh mục quyền.
- Cancel/refund/payment phải kiểm tra owner hoặc role quản lý.
- Email sau giao dịch được phát qua event sau khi transaction thành công.

## Cách đọc theo thay đổi

1. Tìm endpoint trong controller và `Apis.js`.
2. Mở method service tương ứng cùng enum trạng thái.
3. Chỉ đọc entity/repository của bảng bị thay đổi.
4. Kiểm tra unit test service và integration test controller cùng luồng.
5. Nếu sửa callback, test chữ ký sai, callback lặp và thứ tự callback bất thường.

