import { test, expect } from "@playwright/test";

const catalog = [
  { code: "REQUEST_VIEW", label: "Xem phiếu" },
  { code: "REQUEST_CHAT", label: "Chat trong phiếu", requires: "REQUEST_VIEW" },
];
const account = { id: 17, fullName: "Lan", roleName: "Nhân viên", email: "lan@example.org", roleCode: "CONSULTANT", status: "ACTIVE" };
const ticket = { id: 8, class_name: "N5-01", full_name: "Minh", status: "PENDING", revision: 0, reason: "Đổi giờ" };

async function session(page, role, respond) {
  await page.addInitScript(value => {
    localStorage.token = "x." + btoa(JSON.stringify({ exp: Date.now() / 1000 + 3600 })) + ".x";
    localStorage.role = value;
    localStorage.email = "test@example.org";
  }, role);
  await page.route("**/api/**", route => {
    const req = route.request();
    const path = new URL(req.url()).pathname.slice(4);
    const reply = data => route.fulfill({ json: { status: 200, data } });
    if (path === "/auth/me") return reply({ roleCode: role });
    return reply(respond(path, req) ?? []);
  });
}

test("Admin xem trước quyền phụ thuộc, lưu và lọc nhật ký", async ({ page }) => {
  let saved;
  let audited;
  await session(page, "ADMIN", (path, req) => {
    if (path === "/admin/users") return { content: [account], totalElements: 1, totalPages: 1, page: 0 };
    if (path === "/admin/users/17/permissions") {
      if (req.method() === "PUT") saved = req.postDataJSON();
      return { catalog, permissions: catalog.map(c => c.code), version: 3 };
    }
    if (path === "/admin/audit-logs") {
      audited = new URL(req.url()).searchParams.get("targetUserId");
      return [{ id: 2, actor_name: "Admin", actor_id: 1, target_user_id: 17, action_code: "UPDATE_PERMISSIONS", result_code: "OK" }];
    }
  });
  await page.goto("/admin/users");
  await page.getByRole("button", { name: "Phân quyền", exact: true }).click();
  await page.getByLabel("Xem phiếu").uncheck();
  await expect(page.getByLabel("Chat trong phiếu")).not.toBeChecked();
  await expect(page.getByText("Thu hồi · Chat trong phiếu")).toBeVisible();
  await page.getByLabel("Lý do thay đổi").fill("Chuyển bộ phận");
  await page.getByRole("button", { name: "Xác nhận lưu quyền" }).click();
  await expect.poll(() => saved).toEqual({ version: 3, permissions: [], reason: "Chuyển bộ phận" });
  await page.goto("/admin/audit");
  await page.getByLabel("ID người liên quan").fill("17");
  await page.getByRole("button", { name: "Lọc nhật ký" }).click();
  await expect.poll(() => audited).toBe("17");
  await expect(page.getByText("UPDATE_PERMISSIONS", { exact: true })).toBeVisible();
});

test("Nhân viên ghi chú và mất quyền chat khi đang mở phiếu", async ({ page }) => {
  let permissions = ["REQUEST_VIEW", "REQUEST_CHAT", "REQUEST_EDIT"];
  let note = "";
  let message;
  await session(page, "CONSULTANT", (path, req) => {
    if (path === "/me/permissions") return { permissions, role: "CONSULTANT" };
    if (path === "/staff/requests") return [ticket];
    if (path === "/staff/requests/8") return { ...ticket, internal_note: note };
    if (path.endsWith("/note")) note = req.postDataJSON().note;
    if (path.endsWith("/messages") && req.method() === "POST") message = req.postDataJSON().text;
  });
  await page.goto("/staff/requests?id=8");
  await page.getByLabel(/Ghi chú nội bộ/).fill("Gọi lại");
  await page.getByRole("button", { name: "Lưu ghi chú" }).click();
  await expect(page.getByText("Đã lưu ghi chú.")).toBeVisible();
  expect(note).toBe("Gọi lại");
  await page.getByLabel("Tin nhắn", { exact: true }).fill("Xin chào");
  await page.getByRole("button", { name: "Gửi tin" }).click();
  await expect.poll(() => message).toBe("Xin chào");
  permissions = ["REQUEST_VIEW"];
  await page.evaluate(() => window.dispatchEvent(new Event("focus")));
  await expect(page.getByRole("button", { name: "Gửi tin" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Lưu ghi chú" })).toHaveCount(0);
});

test("Học viên gửi lý do, xem và rút phiếu, không thấy ghi chú", async ({ page }) => {
  let body;
  let withdrawn = false;
  await session(page, "STUDENT", (path, req) => {
    if (path === "/me/permissions") return { role: "STUDENT", permissions: ["REQUEST_VIEW", "REQUEST_CREATE", "REQUEST_WITHDRAW", "REQUEST_CHAT"] };
    if (path === "/students/me/enrollments") return [{ id: 7, className: "N5-01", enrollmentStatus: "CONFIRMED", paymentStatus: "PAID" }];
    if (path.endsWith("/transfer-requests")) { body = req.postDataJSON(); return { id: 8 }; }
    if (path === "/students/me/requests") return [ticket];
    if (path.endsWith("/requests/8")) return { ...ticket, status: withdrawn ? "CANCELLED" : "PENDING" };
    if (path.endsWith("/withdraw")) withdrawn = true;
  });
  await page.goto("/lich-su-dang-ky");
  await page.getByRole("button", { name: "Yêu cầu chuyển lớp" }).click();
  await page.getByLabel(/Lý do/).fill("Đổi giờ");
  await page.getByRole("button", { name: "Gửi yêu cầu" }).click();
  await expect(page.getByRole("button", { name: "Rút yêu cầu" })).toBeVisible();
  expect(body).toEqual({ reason: "Đổi giờ" });
  await expect(page.getByLabel(/Ghi chú nội bộ/)).toHaveCount(0);
  page.on("dialog", dialog => dialog.accept());
  await page.getByRole("button", { name: "Rút yêu cầu" }).click();
  await expect(page.getByText("Đã rút phiếu.")).toBeVisible();
});
