import { expect, test } from "@playwright/test";

const ticket = {
  id: 17, class_name: "Tiếng Nhật N5 cuối tuần", status: "PENDING",
  created_at: "2026-12-12T11:25:00", reason: "Mình cần chuyển sang buổi tối.",
};

async function openDesk(page, rows) {
  await page.addInitScript(() => {
    localStorage.token = "x." + btoa(JSON.stringify({ exp: Date.now() / 1000 + 3600 })) + ".x";
    localStorage.role = "STUDENT";
    localStorage.email = "minh@example.org";
  });
  const responses = {
    "/auth/me": { roleCode: "STUDENT", fullName: "Minh" },
    "/me/permissions": { permissions: ["REQUEST_VIEW", "REQUEST_CREATE", "REQUEST_CHAT"] },
    "/students/me/requests": rows,
    "/students/me/requests/17": ticket,
  };
  await page.route("**/api/**", route => {
    const path = new URL(route.request().url()).pathname.slice(4);
    return route.fulfill({ json: { status: 200, data: responses[path] ?? [] } });
  });
  await page.goto("/yeu-cau-cua-toi");
}

test("Yêu cầu của tôi nằm cùng hàng với biểu tượng trong menu học viên", async ({ page }) => {
  for (const width of [1280, 390]) {
    await page.setViewportSize({ width, height: 844 });
    await page.emulateMedia({ colorScheme: width === 1280 ? "dark" : "light" });
    await openDesk(page, []);
    await page.locator(".account-trigger").click();
    const link = page.getByRole("menuitem", { name: "Yêu cầu của tôi" });
    await expect(link).toBeVisible();
    const neighbor = page.getByRole("menuitem", { name: "Kết quả điểm danh" });
    expect((await link.boundingBox()).height).toBe((await neighbor.boundingBox()).height);
    await expect(link.locator("span[aria-hidden=true]")).toBeVisible();
    await link.click();
    await expect(page.getByRole("menu")).toBeHidden();
  }
});

test("Danh sách trống dẫn tới lịch sử đăng ký", async ({ page }) => {
  await openDesk(page, []);
  await expect(page.getByRole("link", { name: "Xem lịch sử đăng ký" })).toHaveAttribute("href", "/lich-su-dang-ky");
  await expect(page.locator(".rq-detail")).toHaveCount(0);
});

test("Chọn phiếu trên điện thoại, quay lại và mở rộng sang desktop", async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 844 });
  await openDesk(page, [ticket]);
  const row = page.getByRole("button", { name: /Tiếng Nhật N5/ });
  await expect(row).toBeVisible();
  const logo = await page.locator(".public-center-name").boundingBox();
  const menu = await page.locator(".public-menu-button").boundingBox();
  const actions = await page.locator(".public-nav-actions").boundingBox();
  expect(logo.x).toBeGreaterThanOrEqual(menu.x + menu.width);
  expect(logo.x + logo.width).toBeLessThanOrEqual(actions.x);
  await row.click();
  await expect(page.getByText(ticket.reason)).toBeVisible();
  await expect(row).toBeHidden();
  await expect(page.getByLabel("Tin nhắn", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  await page.getByRole("button", { name: "Danh sách yêu cầu" }).click();
  await expect(row).toBeVisible();
  await page.setViewportSize({ width: 1280, height: 844 });
  await expect(page.getByText(ticket.reason)).toBeVisible();
  await expect(row).toHaveAttribute("aria-pressed", "true");
});
