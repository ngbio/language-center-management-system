import { useState } from "react";
import { Link, Navigate, useOutletContext } from "react-router-dom";
import StudentChatBubble from "../../components/chat/StudentChatBubble";
import { Thread } from "../../components/chat/CourseChat";
import { endpoints } from "../../configs/Apis";
import { formatDateTime } from "../../utils/api";

export default function LearningMessagesScreen() {
  const { inbox, canChat, role } = useOutletContext();
  const [key, setKey] = useState("");
  const [filter, setFilter] = useState("");
  if (!canChat) return <Navigate to="/login" replace />;
  const teacher = role === "TEACHER";
  const current = inbox.rooms.find(r => r.roomKey === key);
  const groups = new Map();
  for (const room of inbox.rooms) {
    const label = [room.courseName, room.className, room.partnerName].join(" ");
    if (!label.toLowerCase().includes(filter.trim().toLowerCase())) continue;
    if (!groups.has(room.courseId)) groups.set(room.courseId, []);
    groups.get(room.courseId).push(room);
  }
  return <section className="public-container cc-page">
    <h1>Tin nhắn học tập</h1>
    {!teacher && <StudentChatBubble />}
    <p>{teacher ? "Trao đổi riêng với học viên theo từng khóa học." : "Chọn giảng viên để hỏi bài. Với khóa miễn phí, bạn có thể nhắn ngay mà không cần đăng ký lớp."}</p>
    {inbox.loading ? <p role="status">Đang tải hộp thư…</p>
      : inbox.error ? <p role="alert">{inbox.error} <button onClick={() => window.dispatchEvent(new Event("learning-chat-update"))}>Thử lại</button></p>
      : !inbox.rooms.length ? <p>{teacher ? "Chưa có học viên hoặc tin nhắn mới trong các lớp phụ trách." : "Chưa có giảng viên khả dụng."} <Link to={teacher ? "/giao-vien/khoa-hoc" : "/khoa-hoc-cua-toi"}>Xem khóa học →</Link></p>
      : <div className="cc-inbox">
        <aside>
          <input type="search" aria-label="Tìm cuộc trò chuyện" placeholder="Tìm khóa, lớp hoặc tên…" value={filter} onChange={e => setFilter(e.target.value)} />
          {groups.size === 0 && <p>Không tìm thấy kết quả.</p>}
          {[...groups].map(([id, rooms]) => <section key={id}>
            <h2>{rooms[0].courseName}</h2>
            {rooms.map(room => <button type="button" key={room.roomKey} aria-pressed={room.roomKey === key}
              onClick={() => setKey(room.roomKey)}>
              <strong>{room.partnerName}</strong>{room.unread && <b>Chưa đọc</b>}
              <small>{room.className}{teacher && room.enrollmentId ? " · #" + room.enrollmentId : ""}</small>
              {room.lastActivity > 0 && <small>{formatDateTime(room.lastActivity)}</small>}
            </button>)}
          </section>)}
        </aside>
        <div className="course-chat cc-active">
          {current ? <>
            <header><h2>{current.courseName}</h2></header>
            <Thread key={key} room={current} teacher={teacher} courseUrl={endpoints["course-chat"](current.courseId)} />
          </> : <p>Chọn một cuộc trò chuyện để xem tin nhắn.</p>}
        </div>
      </div>}
  </section>;
}
