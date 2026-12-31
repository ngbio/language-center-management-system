import { useAccess } from "../../access/useAccess";
import { useEffect, useRef, useState } from "react";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import "../../styles/PublicSite.css";
import "../../styles/Christmas.css";
import { isChristmas } from "../../configs/uiEvent";
import {
  SESSION_KEYS,
  clearSession,
  isTokenActive,
} from "../../utils/authSession";
import { disconnectFirebaseChat } from "../../services/firebaseChat";
import StudentNotificationBell from "../notifications/StudentNotificationBell";
import { useLearningInbox } from "../chat/useLearningInbox";

export default function PublicLayout() {
  const can = useAccess();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const learning = pathname.startsWith("/on-tap/");
  const [snow, setSnow] = useState(() => localStorage.getItem("christmasSnow") !== "off");
  const accountMenuRef = useRef(null);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [headerScrolled, setHeaderScrolled] = useState(() => window.scrollY > 24);
  const [darkMode, setDarkMode] = useState(() => {
    const savedTheme = localStorage.getItem("publicTheme");
    if (savedTheme) return savedTheme === "dark";
    return window.matchMedia?.("(prefers-color-scheme: dark)").matches ?? false;
  });
  const session = {
    token: localStorage.getItem(SESSION_KEYS.token),
    role: localStorage.getItem(SESSION_KEYS.role),
    email: localStorage.getItem(SESSION_KEYS.email) || "",
  };

  const toggleTheme = () => {
    setDarkMode((current) => {
      const next = !current;
      localStorage.setItem("publicTheme", next ? "dark" : "light");
      return next;
    });
  };

  const logout = async () => {
    await disconnectFirebaseChat();
    clearSession();
    setAccountMenuOpen(false);
    navigate("/");
  };

  const sessionAuthenticated =
    isTokenActive(session.token) && ["STUDENT", "TEACHER", "ADMIN", "CONSULTANT"].includes(session.role);
  const publicAuthenticated =
    sessionAuthenticated && ["STUDENT", "TEACHER", "ADMIN", "CONSULTANT"].includes(session.role);
  const canChat = can("COURSE_CHAT") && sessionAuthenticated && ["STUDENT", "TEACHER"].includes(session.role);
  const inbox = useLearningInbox(canChat ? session.token : null);
  const unread = inbox.rooms.filter(room => room.unread).length;

  useEffect(() => {
    const updateHeader = () => setHeaderScrolled(window.scrollY > 24);
    updateHeader();
    window.addEventListener("scroll", updateHeader, { passive: true });
    return () => window.removeEventListener("scroll", updateHeader);
  }, []);

  useEffect(() => {
    if (!accountMenuOpen) return undefined;
    const closeMenu = (event) => {
      if (!accountMenuRef.current?.contains(event.target)) setAccountMenuOpen(false);
    };
    const closeWithEscape = (event) => {
      if (event.key === "Escape") setAccountMenuOpen(false);
    };
    document.addEventListener("mousedown", closeMenu);
    document.addEventListener("keydown", closeWithEscape);
    return () => {
      document.removeEventListener("mousedown", closeMenu);
      document.removeEventListener("keydown", closeWithEscape);
    };
  }, [accountMenuOpen]);

  useEffect(() => {
    if (!mobileMenuOpen) return undefined;

    const closeWithEscape = (event) => {
      if (event.key === "Escape") setMobileMenuOpen(false);
    };
    const closeOnDesktop = () => {
      if (window.innerWidth > 1100) setMobileMenuOpen(false);
    };

    document.addEventListener("keydown", closeWithEscape);
    window.addEventListener("resize", closeOnDesktop);
    return () => {
      document.removeEventListener("keydown", closeWithEscape);
      window.removeEventListener("resize", closeOnDesktop);
    };
  }, [mobileMenuOpen]);

  const accountLabel = session.email.split("@")[0] || "Tài khoản";

  return (
    <div className={`public-site ${learning ? "public-learning" : ""} ${pathname === "/" ? "public-home" : ""} ${isChristmas ? "christmas-theme" : ""} ${darkMode ? "dark" : ""} ${isChristmas && snow ? "christmas-snow-on" : ""}`}>
      {isChristmas && !learning && <div className="christmas-greeting"><div className="public-container"><span className="christmas-greeting-star" aria-hidden="true">✦</span><p><strong>Mùa của những điều kỳ diệu</strong><span>Giáng sinh an lành · Học thêm một ngôn ngữ, mở thêm một thế giới.</span></p><button type="button" aria-pressed={snow} onClick={() => setSnow((current) => { localStorage.setItem("christmasSnow", current ? "off" : "on"); return !current; })}>{snow ? "Tắt tuyết" : "Bật tuyết"}<span aria-hidden="true"> ❄</span></button></div></div>}
      <header className={`public-header ${headerScrolled ? "is-scrolled" : ""}`}>
        <div className="public-container public-nav">
          <nav id="public-main-nav" className={`public-main-nav ${mobileMenuOpen ? "is-open" : ""}`} aria-label="Điều hướng chính">
            <NavLink to="/" end onClick={() => setMobileMenuOpen(false)}>Trang chủ</NavLink>
            <NavLink to="/khoa-hoc" onClick={() => setMobileMenuOpen(false)}>Khóa học</NavLink>
            <NavLink to="/ngon-ngu" onClick={() => setMobileMenuOpen(false)}>Ngôn ngữ</NavLink>
            <NavLink to="/lop-hoc" onClick={() => setMobileMenuOpen(false)}>Lớp đang mở</NavLink>
            {canChat && <NavLink to="/tin-nhan-hoc-tap" className="cc-nav" onClick={() => setMobileMenuOpen(false)}>
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                <path d="M5 18 3 22V6a3 3 0 0 1 3-3h12a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3H5Z" /><path d="M7 8h10m-10 5h6" />
              </svg>
              Tin nhắn học tập
              {unread > 0 && <b aria-label={unread + " cuộc trò chuyện chưa đọc"}>{unread}</b>}
            </NavLink>}
          </nav>
          <Link className="public-center-name" to="/">Lingua Center</Link>
          <div className="public-nav-actions">
            <button
              className="theme-toggle"
              type="button"
              onClick={toggleTheme}
              aria-label={darkMode ? "Chuyển sang giao diện sáng" : "Chuyển sang giao diện tối"}
              title={darkMode ? "Giao diện sáng" : "Giao diện tối"}
            >
              <span aria-hidden="true">{darkMode ? "☀" : "☾"}</span>
            </button>
            {!sessionAuthenticated && <Link className="public-register" to="/register">Đăng ký tài khoản</Link>}
            {!sessionAuthenticated && <Link className="public-login" to="/login" aria-label="Đăng nhập"><span>Đăng nhập</span><svg className="public-login-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true"><circle cx="12" cy="8" r="4" /><path d="M4 21v-2a8 8 0 0 1 16 0v2" /></svg></Link>}
            {sessionAuthenticated && session.role === "STUDENT" && <StudentNotificationBell />}
            {publicAuthenticated && (
              <div className="public-account" ref={accountMenuRef}>
                <button className="account-trigger" type="button" aria-haspopup="menu" aria-expanded={accountMenuOpen} onClick={() => setAccountMenuOpen((open) => !open)}>
                  <span className="account-avatar" aria-hidden="true">{accountLabel.charAt(0).toUpperCase()}</span>
                  <span className="account-summary">
                    <strong>{accountLabel}</strong>
                    <small>{session.role === "STUDENT" ? "Học viên" : session.role === "TEACHER" ? "Giáo viên" : session.role === "CONSULTANT" ? "Nhân viên tư vấn" : "Quản trị viên"}</small>
                  </span>
                  <span className={`account-chevron ${accountMenuOpen ? "open" : ""}`} aria-hidden="true">⌄</span>
                </button>
                {accountMenuOpen && (
                  <div className="account-menu" role="menu">
                    <div className="account-menu-heading"><strong>Xin chào, {accountLabel}</strong><span>{session.email}</span></div>
                    {session.role === "STUDENT" && <Link role="menuitem" to="/khoa-hoc-cua-toi" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">▣</span> Khóa học của tôi</Link>}
                    {session.role === "STUDENT" && <Link role="menuitem" to="/lop-hoc-cua-toi" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">▤</span> Lớp học & thời khóa biểu</Link>}
                    {session.role === "STUDENT" && can("REQUEST_VIEW") && <Link role="menuitem" to="/yeu-cau-cua-toi" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">⇄</span> Yêu cầu của tôi</Link>}
                    {session.role === "STUDENT" && <Link role="menuitem" to="/diem-danh" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">✓</span> Kết quả điểm danh</Link>}
                    {session.role === "STUDENT" && <Link role="menuitem" to="/lich-su-dang-ky" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">↻</span> Lịch sử đăng ký & thanh toán</Link>}
                    {session.role === "TEACHER" && <Link role="menuitem" to="/giao-vien/khoa-hoc" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">▣</span> Khóa học phụ trách</Link>}
                    {session.role === "TEACHER" && <Link role="menuitem" to="/giao-vien/lop-hoc" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">▤</span> Lớp học & thời khóa biểu</Link>}
                    {session.role === "TEACHER" && <Link role="menuitem" to="/giao-vien/diem-danh" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">✓</span> Quản lý buổi học & điểm danh</Link>}
                    {session.role === "TEACHER" && <Link role="menuitem" to="/giao-vien/thong-tin-ca-nhan" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">◎</span> Thông tin cá nhân</Link>}
                    {session.role === "ADMIN" && <Link role="menuitem" to="/admin" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">▦</span> Trang quản trị</Link>}
                    {session.role === "CONSULTANT" && <Link role="menuitem" to="/staff" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">C</span> Cổng nhân viên tư vấn</Link>}
                    {session.role === "STUDENT" && <Link role="menuitem" to="/thong-tin-ca-nhan" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">◎</span> Thông tin cá nhân</Link>}
                    <Link role="menuitem" to="/doi-mat-khau" onClick={() => setAccountMenuOpen(false)}><span aria-hidden="true">🔒</span> Đổi mật khẩu</Link>
                    <a role="menuitem" href="mailto:hello@linguacenter.vn"><span aria-hidden="true">?</span> Hỗ trợ học tập</a>
                    <button className="account-logout" role="menuitem" type="button" onClick={logout}><span aria-hidden="true">↪</span> Đăng xuất</button>
                  </div>
                )}
              </div>
            )}
            <button
              className={`public-menu-button ${mobileMenuOpen ? "is-open" : ""}`}
              type="button"
              aria-label={mobileMenuOpen ? "Đóng menu" : "Mở menu"}
              aria-expanded={mobileMenuOpen}
              aria-controls="public-main-nav"
              onClick={() => {
                setAccountMenuOpen(false);
                setMobileMenuOpen((open) => !open);
              }}
            >
              <span />
              <span />
              <span />
            </button>
          </div>
        </div>
        {mobileMenuOpen && (
          <button
            className="public-nav-backdrop"
            type="button"
            aria-label="Đóng menu"
            onClick={() => setMobileMenuOpen(false)}
          />
        )}
      </header>

      <main><Outlet context={{ inbox, canChat, role: session.role }} /></main>


      <footer className="public-footer">
        <div className="public-container footer-grid">
          <div>
            <Link className="public-brand footer-brand" to="/">
              <span className="public-brand-mark">LC</span>
              <span><strong>Lingua Center</strong><small>Learn. Grow. Connect.</small></span>
            </Link>
            <p>Nền tảng học ngoại ngữ với lộ trình rõ ràng, nội dung dễ tiếp cận và lớp học linh hoạt.</p>
          </div>
          <div><h3>Khám phá</h3><Link to="/khoa-hoc">Khóa học</Link><Link to="/ngon-ngu">Ngôn ngữ</Link><Link to="/lop-hoc">Lớp đang mở</Link>{!sessionAuthenticated && <><Link to="/staff/login">Cổng nhân viên</Link><Link to="/admin/login">Cổng quản trị</Link></>}</div>
          <div><h3>Liên hệ</h3><span>028 7300 1234</span><span>hello@linguacenter.vn</span><span>TP. Hồ Chí Minh, Việt Nam</span></div>
        </div>
        <div className="public-container footer-bottom"><span>© 2026 Lingua Center</span><span>Học hôm nay, mở lối ngày mai.</span></div>
      </footer>
    </div>
  );
}
