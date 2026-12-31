import { useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { SESSION_KEYS, clearSession } from "../utils/authSession";
import SeasonalAccent from "./SeasonalAccent";

const navigation = [
  ["/admin/profile", "A", "Hồ sơ cá nhân"],
  ["/admin/system-logs", "!", "Nhật ký hệ thống"],
  ["/admin", "▦", "Tổng quan"],
  ["/admin/users", "◎", "Người dùng"],
  ["/admin/audit", "≡", "Nhật ký thao tác"],
  ["/admin/requests", "↔", "Phiếu chuyển lớp"],
  ["/admin/languages", "文", "Ngôn ngữ"],
  ["/admin/levels", "⌁", "Trình độ"],
  ["/admin/courses", "▤", "Khóa học"],
  ["/admin/rooms", "⌂", "Phòng học"],
  ["/admin/classes", "◫", "Lớp học"],
  ["/admin/enrollments", "✓", "Đăng ký học"],
  ["/admin/refunds", "↩", "Hoàn tiền"],
  ["/admin/change-password", "🔒", "Đổi mật khẩu"],
];

export default function AdminLayout() {
  const [open, setOpen] = useState(false);
  const navigate = useNavigate();
  const logout = () => {
    clearSession();
    navigate("/admin/login", { replace: true });
  };

  return (
    <div className="admin-shell">
      <aside className={`sidebar ${open ? "is-open" : ""}`}>
        <div className="brand">
          <span className="brand-mark">LC</span>
          <div>
            <strong>Lingua Center</strong>
            <small>Admin workspace</small>
          </div>
        </div>
        <SeasonalAccent />
        <nav>
          {navigation.map(([to, icon, label]) => (
            <NavLink
              key={to}
              to={to}
              end={to === "/admin"}
              onClick={() => setOpen(false)}
            >
              <span className="nav-icon">{icon}</span>
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <span className="avatar">A</span>
          <div>
            <strong>Administrator</strong>
            <small>{localStorage.getItem(SESSION_KEYS.email)}</small>
          </div>
        </div>
      </aside>
      {open && (
        <button className="sidebar-backdrop" type="button" aria-label="Đóng menu" onClick={() => setOpen(false)} />
      )}
      <main className="admin-main">
        <header className="topbar">
          <button className="menu-button" type="button" aria-label="Mở menu" aria-expanded={open} onClick={() => setOpen(true)}>
            ☰
          </button>
          <span>Hệ thống quản lý trung tâm ngoại ngữ</span>
          <div className="topbar-actions">
            <span className="online-dot">Đang hoạt động</span>
            <button className="logout-button" onClick={logout} type="button">
              Đăng xuất
            </button>
          </div>
        </header>
        <div className="page-container">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
