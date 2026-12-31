import { test, expect } from "@playwright/test";

test("admin can assign a teacher directly to a free course without a class", async ({ page }) => {
  await page.addInitScript(() => {
    localStorage.token = "x." + btoa(JSON.stringify({ exp: Date.now() / 1000 + 3600 })) + ".x";
    localStorage.role = "ADMIN";
    localStorage.email = "admin@example.org";
  });
  let saved;
  await page.route("**/api/**", route => {
    const req = route.request();
    const path = new URL(req.url()).pathname;
    const reply = data => route.fulfill({ json: { status: 200, data } });
    if (path.endsWith("/auth/me")) return reply({ roleCode: "ADMIN" });
    if (path.endsWith("/admin/courses")) return reply({ content: [
      { id: 7, courseName: "Kana", courseCode: "K7", tuitionFee: 0, status: "ACTIVE" },
      { id: 8, courseName: "Paid", courseCode: "K8", tuitionFee: 100, status: "ACTIVE" },
    ] });
    if (path.endsWith("/admin/teachers")) return reply([{ id: 18, fullName: "An", teacherCode: "GV18" }]);
    if (path.endsWith("/admin/courses/7/chat-teacher")) {
      if (req.method() === "PUT") saved = req.postDataJSON().teacherId;
      return reply({ teacherId: saved ?? null });
    }
    return reply([]);
  });
  await page.goto("/admin/courses");
  const open = page.getByRole("button", { name: "Giảng viên chat" });
  await expect(open).toHaveCount(1);
  await open.click();
  await page.getByRole("dialog").getByRole("combobox").selectOption("18");
  await page.getByRole("button", { name: "Lưu phân công" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  expect(saved).toBe(18);
  await open.click();
  await expect(page.getByRole("dialog").getByRole("combobox")).toHaveValue("18");
});

for (const role of ["STUDENT", "TEACHER"]) {
  test(role + " can open a free course thread in the learning inbox", async ({ page }) => {
    await page.addInitScript(value => {
      localStorage.token = "x." + btoa(JSON.stringify({ exp: Date.now() / 1000 + 3600 })) + ".x";
      localStorage.role = value;
      localStorage.email = "chat@example.org";
    }, role);
    const teacher = role === "TEACHER";
    const partner = teacher ? "Lan" : "Minh";
    let unread = true;
    const messages = [{ id: "abcdefghijklmnopqrst", text: "Xin chào", role: teacher ? "STUDENT" : "TEACHER", createdAt: Date.now() }];
    await page.route("**/api/**", route => {
      const req = route.request();
      const path = new URL(req.url()).pathname;
      const reply = data => route.fulfill({ json: { status: 200, data } });
      if (path === "/api/me/permissions") return reply({ role, permissions: ["COURSE_CHAT"] });
      if (path === "/api/courses") return reply({ content: [{ id: 7, courseName: "Kana", tuitionFee: 0 }] });
      if (path === "/api/chat/courses" || path === "/api/chat/courses/7") {
        return reply([{ roomKey: "free-7-3-4", courseId: 7, courseName: "Kana", className: "Khóa miễn phí", partnerName: partner, unread }]);
      }
      if (path.endsWith("/free/free-7-3-4/read/abcdefghijklmnopqrst")) {
        unread = false;
        return reply(null);
      }
      if (path.endsWith("/7/free/free-7-3-4/messages")) {
        if (req.method() === "POST") messages.push({ id: "n", text: req.postDataJSON().text, role, createdAt: Date.now() });
        return reply(messages);
      }
      return reply([]);
    });
    await page.goto(teacher ? "/giao-vien/khoa-hoc" : "/khoa-hoc-cua-toi");
    if (!teacher) await expect(page.getByRole("button", { name: "Chat với giảng viên" })).toBeVisible();
    const link = page.getByRole("link", { name: /Tin nhắn học tập/ });
    await expect(link).toContainText("1");
    await link.click();
    await page.getByRole("button", { name: new RegExp(partner) }).click();
    await expect(page.getByRole("log")).toContainText("Xin chào");
    await expect(link).not.toContainText("1");
    await page.locator("textarea").fill("Hỏi bài Kana");
    await page.getByRole("button", { name: "Gửi" }).click();
    await expect(page.getByRole("log")).toContainText("Hỏi bài Kana");
    expect(await page.evaluate(() => document.body.scrollWidth <= window.innerWidth)).toBeTruthy();
  });
}

for (const role of ["STUDENT", "TEACHER"]) {
  test(role + " opens a private thread inside the selected course", async ({ page }) => {
    const teacher = role === "TEACHER";
    await page.addInitScript(value => {
      localStorage.token = "x." + btoa(JSON.stringify({ exp: Date.now() / 1000 + 3600 })) + ".x";
      localStorage.role = value;
      localStorage.email = "chat@example.org";
    }, role);
    const messages = [];
    await page.route("**/api/**", route => {
      const req = route.request();
      const path = new URL(req.url()).pathname;
      const reply = data => route.fulfill({ json: { status: 200, data } });
      if (path === "/api/me/permissions") return reply({ role, permissions: ["COURSE_CHAT"] });
      if (path.endsWith("/me/courses")) return reply([{ id: 7, courseName: "Tiếng Nhật", tuitionFee: 100 }]);
      if (path.endsWith("/chat/courses/7")) return reply([
        { enrollmentId: 12, roomKey: "1-12-2-3", className: "N5 A", partnerName: "Lan" },
        { enrollmentId: 13, roomKey: "2-13-2-4", className: "N5 B", partnerName: "Minh" },
      ]);
      if (path.endsWith("/chat/courses/7/12/1-12-2-3/messages")) {
        if (req.method() === "POST") messages.push({ text: req.postDataJSON().text, role, id: "m", createdAt: Date.now() });
        return reply(messages);
      }
      return reply([]);
    });
    await page.goto(teacher ? "/giao-vien/khoa-hoc" : "/khoa-hoc-cua-toi");
    await expect(page.locator(".chat-fab")).toHaveCount(0);
    await page.getByRole("button", { name: teacher ? "Tin nhắn học viên" : "Chat với giảng viên" }).click();
    const dlg = page.getByRole("dialog");
    await dlg.getByRole("combobox").selectOption("1-12-2-3");
    await dlg.locator("textarea").fill("Hỏi bài 5");
    await dlg.getByRole("button", { name: "Gửi" }).click();
    await expect(dlg.getByRole("log")).toContainText("Hỏi bài 5");
    await dlg.getByRole("combobox").selectOption("2-13-2-4");
    await expect(dlg.getByRole("log")).toContainText("Minh");
    await expect(dlg.getByRole("log")).not.toContainText("Hỏi bài 5");
    await page.keyboard.press("Escape");
    await expect(dlg).toHaveCount(0);
  });
}
