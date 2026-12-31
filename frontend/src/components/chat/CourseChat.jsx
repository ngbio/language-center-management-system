import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { authApis, endpoints } from "../../configs/Apis";
import { apiData, apiError, formatDateTime } from "../../utils/api";
import "../../styles/CourseChat.css";

export default function CourseChat({ courseId, title, teacher = false, free = false }) {
  const [open, setOpen] = useState(false);
  return <>
    <button type="button" className="course-chat-trigger" onClick={() => setOpen(true)}>
      {teacher ? "Tin nhắn học viên" : "Chat với giảng viên"}
    </button>
    {open && createPortal(<Inbox key={courseId} title={title} teacher={teacher} free={free}
      url={endpoints["course-chat"](courseId)} close={() => setOpen(false)} />, document.body)}
  </>;
}

function Inbox({ title, teacher, url, close, free }) {
  const dialog = useRef(null);
  const [rooms, setRooms] = useState(null);
  const [selected, setSelected] = useState(null);
  const [filter, setFilter] = useState("");
  const [error, setError] = useState("");
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => element.close();
  }, []);
  useEffect(() => {
    let active = true;
    let timer;
    async function refresh() {
      try {
        const items = apiData(await authApis().get(url)) || [];
        if (!active) return;
        setRooms(items);
        setError("");
        setSelected(prev => items.find(item => item.roomKey === prev?.roomKey)
          || (items.length === 1 ? items[0] : null));
      } catch (e) {
        if (active) setError(apiError(e));
      } finally {
        if (active && teacher) timer = setTimeout(refresh, 15000);
      }
    }
    refresh();
    return () => { active = false; clearTimeout(timer); };
  }, [teacher, url]);

  const visible = rooms?.filter(r => (r.className + " " + r.partnerName)
    .toLowerCase().includes(filter.trim().toLowerCase()));
  return <dialog className="course-chat" ref={dialog} aria-label="Tin nhắn khóa học" onCancel={close}>
    <header><div><small>{teacher ? "TIN NHẮN HỌC VIÊN" : "TRAO ĐỔI VỚI GIẢNG VIÊN"}</small>
      <h2>{title}</h2></div><button type="button" aria-label="Đóng chat" onClick={close}>×</button></header>
    {error ? <p role="alert">{error}</p> : !rooms ? <p>Đang tải lớp học…</p>
      : !rooms.length ? <p>{teacher ? "Chưa có học viên đủ điều kiện trong các lớp phụ trách."
        : free ? "Khóa miễn phí này chưa có giảng viên đang phụ trách lớp để trò chuyện."
        : "Chưa có giảng viên khả dụng. Với khóa có phí, bạn cần đăng ký lớp và hoàn tất học phí."}</p>
      : <>
        {rooms.length > 1 && <div className="cc-picker">
          {teacher && <input aria-label="Tìm lớp hoặc học viên" placeholder="Tìm lớp hoặc học viên"
            value={filter} onChange={e => { setFilter(e.target.value); setSelected(null); }} />}
          <select aria-label="Chọn cuộc trò chuyện" value={selected?.roomKey || ""}
            onChange={e => setSelected(rooms.find(r => r.roomKey === e.target.value))}>
            <option value="">{visible.length ? "Chọn lớp và người nhận" : "Không tìm thấy kết quả"}</option>
            {visible.map(r => <option key={r.roomKey} value={r.roomKey}>
              {r.className} · {r.partnerName}{teacher && r.enrollmentId ? " (#" + r.enrollmentId + ")" : ""}
              {r.lastActivity ? " · " + formatDateTime(r.lastActivity) : ""}
            </option>)}
          </select>
        </div>}
        {selected && <Thread key={selected.roomKey} room={selected} teacher={teacher} courseUrl={url} />}
      </>}
  </dialog>;
}

export function Thread({ room, teacher, courseUrl }) {
  const base = courseUrl + "/" + (room.enrollmentId ?? "free") + "/" + room.roomKey;
  const url = base + "/messages";
  const [messages, setMessages] = useState(null);
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");
  const [blocked, setBlocked] = useState(false);
  const [older, setOlder] = useState(null);
  const [loadingOlder, setLoadingOlder] = useState(false);
  const [version, setVersion] = useState(0);
  const log = useRef(null);
  const atBottom = useRef(true);
  const lastRead = useRef(null);
  const role = teacher ? "TEACHER" : "STUDENT";

  function handleFailure(e) {
    if ([401, 403].includes(e.response?.status)) {
      setBlocked(true);
      setMessages(null);
    }
    setError(apiError(e));
  }

  useEffect(() => {
    if (blocked) return;
    let active = true;
    let timer;
    async function refresh() {
      try {
        if (document.hidden) return;
        const page = apiData(await authApis().get(url));
        if (!active) return;
        setMessages(previous => {
          if (!previous) return page;
          const seen = new Set(previous.map(m => m.id));
          const next = page.filter(m => !seen.has(m.id));
          return next.length ? [...previous, ...next] : previous;
        });
        setOlder(prev => prev ?? (page.length === 40));
      } catch (e) {
        if (active) handleFailure(e);
      } finally {
        if (active) timer = setTimeout(refresh, 4000);
      }
    }
    refresh();
    return () => { active = false; clearTimeout(timer); };
  }, [url, version, blocked]);

  useEffect(() => {
    if (atBottom.current && log.current) log.current.scrollTop = log.current.scrollHeight;
  }, [messages]);

  const latest = messages?.at(-1);
  useEffect(() => {
    const article = log.current?.lastElementChild;
    if (!article || !latest || latest.role === role || lastRead.current === latest.id) return;
    let active = true;
    let pending = false;
    async function markVisibleRead() {
      if (!active || pending || document.hidden || !atBottom.current || lastRead.current === latest.id) return;
      const bounds = article.getBoundingClientRect();
      if (bounds.bottom <= 0 || bounds.bottom > window.innerHeight) return;
      pending = true;
      try {
        await authApis().post(base + "/read/" + latest.id);
        lastRead.current = latest.id;
        window.dispatchEvent(new Event("learning-chat-update"));
      } catch (e) {
        if (active) handleFailure(e);
      } finally {
        pending = false;
      }
    }
    const observer = new IntersectionObserver(entries => {
      if (entries.some(entry => entry.isIntersecting)) markVisibleRead();
    });
    observer.observe(article.lastElementChild);
    document.addEventListener("visibilitychange", markVisibleRead);
    return () => {
      active = false;
      observer.disconnect();
      document.removeEventListener("visibilitychange", markVisibleRead);
    };
  }, [base, latest, role, version]);

  async function loadOlder() {
    setLoadingOlder(true);
    try {
      const page = apiData(await authApis().get(url, { params: { before: messages[0].id } }));
      setOlder(page.length === 40);
      atBottom.current = false;
      setMessages(prev => [...page, ...prev]);
    } catch (e) { handleFailure(e); }
    finally { setLoadingOlder(false); }
  }

  async function submit(event) {
    event.preventDefault();
    if (!text.trim() || sending || blocked) return;
    setSending(true);
    setError("");
    try {
      await authApis().post(url, { text: text.trim() });
      window.dispatchEvent(new Event("learning-chat-update"));
      setText("");
      atBottom.current = true;
      setVersion(v => v + 1);
    } catch (e) { handleFailure(e); }
    finally { setSending(false); }
  }

  return <>
    <div className="cc-partner"><strong>{room.partnerName}</strong> · {room.className}</div>
    <div className="cc-log" role="log" ref={log} onScroll={e => {
      const el = e.currentTarget;
      atBottom.current = el.scrollHeight - el.clientHeight - el.scrollTop < 45;
    }}>
      {older && messages?.length > 0 && <button disabled={loadingOlder} onClick={loadOlder}>Xem tin cũ hơn</button>}
      {!messages && !error && <p>Đang tải tin nhắn…</p>}
      {messages?.length === 0 && <p>Bắt đầu trao đổi riêng với {room.partnerName} về bài học.</p>}
      {messages?.map(m => <article className={m.role === role ? "cc-mine" : ""} key={m.id}>
        <div>{m.text}</div><small>{formatDateTime(m.createdAt)}</small>
      </article>)}
    </div>
    {error && <p role="alert">{error} {!blocked && <button onClick={() => { setError(""); setVersion(v => v + 1); }}>Tải lại</button>}</p>}
    <form onSubmit={submit}>
      <textarea rows={2} maxLength={2000} aria-label="Tin nhắn" placeholder="Nhập tin nhắn…"
        disabled={blocked || sending || !messages} value={text} onChange={e => setText(e.target.value)} />
      <button disabled={blocked || sending || !text.trim()}>{sending ? "Đang gửi…" : "Gửi"}</button>
    </form>
  </>;
}
