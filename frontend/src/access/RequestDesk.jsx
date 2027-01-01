import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { authApis } from "../configs/Apis";
import { apiData, apiError, formatDate, formatDateTime } from "../utils/api";
import { ErrorAlert } from "../components/AdminUi";
import { useAccess } from "./useAccess";
import "./RequestDesk.css";

const paths = {
  swap: "M3 7h17l-4-4M21 17H4l4 4",
  refresh: "M20 5v5h-5M4 19v-5h5M20 10A8 8 0 0 0 5 8M4 14a8 8 0 0 0 15 2",
  chat: "M21 11a9 8 0 0 1-9 8 12 12 0 0 1-4-.7L3 21l1.4-5.7A9 8 0 1 1 21 11ZM8 10h8m-8 4h5",
  send: "M21 3 3 10l8 3 3 8 7-18ZM11 13 21 3",
  back: "M20 12H4m7-7-7 7 7 7",
  file: "M5 3h10l4 4v14H5ZM9 11h6m-6 4h4",
};
function Icon({ name }) {
  return <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none"
    stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
    <path d={paths[name]} />
  </svg>;
}

function Status({ value }) {
  return <span className={"rq-status" + (value === "PENDING" ? " pending" : "")}>{labels[value] || value}</span>;
}

const labels = { PENDING: "Chờ duyệt", CANCELLED: "Đã rút", COMPLETED: "Đã chuyển lớp", REJECTED: "Đã từ chối", EXPIRED: "Hết hiệu lực" };

export default function RequestDesk({ student = false }) {
  const can = useAccess();
  const [search, setSearch] = useSearchParams();
  const id = search.get("id");
  const [compact, setCompact] = useState(() => window.matchMedia("(max-width: 760px)").matches);
  useEffect(() => {
    const media = window.matchMedia("(max-width: 760px)");
    const resize = () => setCompact(media.matches);
    media.addEventListener("change", resize);
    return () => media.removeEventListener("change", resize);
  }, []);
  const url = student ? "/students/me/requests" : "/staff/requests";
  const [rows, setRows] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [more, setMore] = useState(false);
  const allowed = can("REQUEST_VIEW") && (!student || localStorage.getItem("role") === "STUDENT");
  const load = useCallback(async (before) => {
    if (!allowed) return;
    setBusy(true);
    setError("");
    try {
      const data = apiData(await authApis().get(url, { params: { before } }));
      setRows(old => before ? [...old, ...data] : data);
      setMore(data.length === 30);
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }, [url, allowed]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [load]);

  const selected = /^\d+$/.test(id) ? id : null;
  const current = selected || (!compact && rows?.[0]?.id);
  const history = student && can("REQUEST_CREATE");
  return <section className={student ? "public-container rq-desk" : "rq-desk"}>
    <header className="rq-heading">
      <div>
        <h1>{student ? "Yêu cầu của tôi" : "Phiếu chuyển lớp"}</h1>
        <p>{student ? "Theo dõi yêu cầu chuyển lớp và trao đổi với trung tâm." : "Xem lý do, ghi chú và trao đổi với học viên."}</p>
      </div>
      {allowed && <button className="rq-control" aria-label="Làm mới danh sách" disabled={busy} onClick={() => load()}>
        <Icon name="refresh" /><span>Làm mới</span>
      </button>}
    </header>
    <ErrorAlert message={error} />
    {!allowed || (!current && !rows?.length) ? <div className="rq-card rq-empty" role="status">
      <span className="rq-symbol"><Icon name="swap" /></span>
      <h2>{!allowed ? "Chưa có quyền xem phiếu." : error ? "Không tải được yêu cầu" : busy || !rows ? "Đang tải…" : "Chưa có yêu cầu chuyển lớp"}</h2>
      {allowed && !error && !busy && rows && history && <>
        <p>Chọn lớp trong lịch sử đăng ký để gửi yêu cầu chuyển lớp.</p>
        <Link to="/lich-su-dang-ky" className="rq-action">Xem lịch sử đăng ký</Link>
      </>}
    </div> : <div className={"rq-grid" + (selected ? " rq-selected" : "")}>
      <aside className="rq-card rq-index" aria-label="Danh sách yêu cầu">
        <h2><Icon name="file" />Danh sách yêu cầu</h2>
        <div className="rq-rows">
          {rows?.map(row => <button key={row.id} aria-pressed={String(row.id) === String(current)}
            onClick={() => setSearch({ id: String(row.id) })}>
            <span className="rq-line"><span>#{row.id}</span><Status value={row.status} /></span>
            <strong>{row.class_name}{row.target_class_name && " → " + row.target_class_name}</strong>
            {!student && <span>{row.full_name}</span>}
            <small>{formatDate(row.created_at)}</small>
          </button>)}
          {more && <button disabled={busy} onClick={() => load(rows.at(-1).id)}>Xem thêm</button>}
        </div>
        {history && <Link to="/lich-su-dang-ky"><Icon name="swap" />Yêu cầu chuyển lớp</Link>}
      </aside>
      <div className="rq-detail">
        <button className="rq-back" onClick={() => setSearch({})}><Icon name="back" />Danh sách yêu cầu</button>
        {current && <Detail key={url + current} url={url + "/" + current} student={student} refresh={load} />}
      </div>
    </div>}
  </section>;
}

function Detail({ url, student, refresh }) {
  const can = useAccess();
  const [item, setItem] = useState(null);
  const [reason, setReason] = useState("");
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const load = useCallback(async () => {
    setError("");
    try {
      const data = apiData(await authApis().get(url));
      setItem(data);
      setNote(data.internal_note || "");
    } catch (err) { setError(apiError(err)); }
  }, [url]);
  useEffect(() => {
    const timer = setTimeout(load, 0);
    return () => clearTimeout(timer);
  }, [load]);

  async function decide(decision) {
    const approve = decision === "APPROVE";
    if (!window.confirm(approve
      ? "Chuyển " + item.full_name + " sang lớp " + item.target_class_name + " ngay?"
      : "Từ chối yêu cầu và gửi lý do cho học viên?")) return;
    setBusy(true);
    setNotice("");
    setError("");
    try {
      await authApis().post(url + "/decision", {
        version: item.revision, decision, reason: approve ? undefined : reason.trim(),
      });
      setNotice(approve ? "Đã chuyển lớp cho học viên." : "Đã từ chối yêu cầu.");
      await load();
      await refresh();
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }

  async function save() {
    if (student && !window.confirm("Rút yêu cầu chuyển lớp này?")) return;
    setBusy(true);
    setNotice("");
    try {
      const version = item.revision;
      if (student) await authApis().post(url + "/withdraw", { version });
      else await authApis().patch(url + "/note", { note, version });
      setNotice(student ? "Đã rút phiếu." : "Đã lưu ghi chú.");
      await load();
      await refresh();
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }

  const open = item?.status === "PENDING";
  return <article className="rq-card">
    <div className="rq-summary">
      <ErrorAlert message={error} />
      {notice && <p role="status" className="rq-notice">{notice}</p>}
      <div className="rq-line">
        <span className="rq-meta"><Icon name="swap" />Chuyển lớp {item && "#" + item.id}</span>
        <button className="rq-control" aria-label="Tải lại phiếu" title="Tải lại phiếu" disabled={busy} onClick={load}><Icon name="refresh" /></button>
      </div>
      {!item && !error && <p role="status">Đang tải phiếu…</p>}
      {item && <>
        <div className="rq-line"><h2>{item.class_name}</h2><Status value={item.status} /></div>
        <p className="rq-info">{!student && item.full_name + " · "}Gửi lúc {formatDateTime(item.created_at)}</p>
        <p>{item.target_class_id
          ? "Lớp đích · " + item.target_class_code + " · " + item.target_class_name + " · Khai giảng " + formatDate(item.target_start_date)
          : open ? "Phiếu cũ chưa có lớp đích. Học viên cần rút phiếu và chọn lớp mới." : "Chưa chọn lớp đích"}</p>
        {item.decided_at && <p className="rq-info">{item.decided_by_name && item.decided_by_name + " · "}Xử lý lúc {formatDateTime(item.decided_at)}</p>}
        {item.decision_reason && <div className="rq-reason"><strong>{item.status === "EXPIRED" ? "Lý do hết hiệu lực" : "Lý do từ chối"}</strong><p>{item.decision_reason}</p></div>}
        <div className="rq-reason"><strong>Lý do chuyển lớp</strong><p>{item.reason || "Không ghi lý do"}</p></div>
        {student && open && can("REQUEST_WITHDRAW") &&
          <button className="rq-withdraw" onClick={save} disabled={busy}>Rút yêu cầu</button>}
        {!student && <div className="pq-form"><label>Ghi chú nội bộ · học viên không thấy
          <textarea maxLength={2000} value={note} readOnly={!open || !can("REQUEST_EDIT")}
            onChange={e => setNote(e.target.value)} /></label>
          {open && can("REQUEST_EDIT") &&
            <button className="rq-action" onClick={save} disabled={busy || note === item.internal_note}>Lưu ghi chú</button>}
        </div>}
        {!student && open && can("TRANSFER_DECIDE") && <div className="pq-form">
          <button className="rq-action" disabled={busy || !item.target_class_id}
            onClick={() => decide("APPROVE")}>Duyệt và chuyển lớp</button>
          <label>Lý do từ chối (học viên sẽ thấy)
            <textarea maxLength={500} disabled={busy} value={reason} onChange={e => setReason(e.target.value)} />
          </label>
          <button className="rq-withdraw" disabled={busy || !reason.trim()}
            onClick={() => decide("REJECT")}>Từ chối yêu cầu</button>
        </div>}
      </>}
    </div>
    {item && can("REQUEST_CHAT") && <Thread url={url + "/messages"} open={open} student={student} />}
  </article>;
}

function Thread({ url, open, student }) {
  const thread = useRef(null);
  const follow = useRef(true);
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [more, setMore] = useState(false);
  const [revision, setRevision] = useState(0);
  const last = messages.at(-1)?.id || 0;
  useEffect(() => {
    if (follow.current) thread.current.scrollTop = thread.current.scrollHeight;
  }, [last]);
  useEffect(() => {
    const controller = new AbortController();
    let timer;
    async function poll() {
      try {
        const data = apiData(await authApis().get(url, { signal: controller.signal, params: { after: last || undefined } }));
        if (controller.signal.aborted) return;
        if (!last) setMore(data.length === 40);
        if (data.length) setMessages(old => [...old, ...data]);
        setError("");
      } catch (err) {
        if (controller.signal.aborted) return;
        setError(apiError(err));
        if (err.response?.status === 403) setMessages([]);
      }
      if (open) timer = setTimeout(poll, 4000);
    }
    poll();
    return () => { clearTimeout(timer); controller.abort(); };
  }, [last, revision, open, url]);

  async function older() {
    setBusy(true);
    try {
      const page = apiData(await authApis().get(url, { params: { before: messages[0].id } }));
      setMessages(current => [...page, ...current]);
      setMore(page.length === 40);
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }
  async function send(event) {
    event.preventDefault();
    if (!text.trim() || busy) return;
    setBusy(true);
    try {
      await authApis().post(url, { text: text.trim() });
      follow.current = true;
      setText("");
      setRevision(v => v + 1);
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }

  return <section className="rq-chat">
    <h3><Icon name="chat" />Trao đổi trong phiếu</h3>
    <ErrorAlert message={error} />
    {more && <button className="rq-control" disabled={busy} onClick={older}>Tin cũ hơn</button>}
    <div className="rq-thread" aria-live="polite" ref={thread} onScroll={({ currentTarget: el }) => {
      follow.current = el.scrollHeight - el.scrollTop - el.clientHeight < 32;
    }}>
      {!messages.length && !error && <p className="rq-info">Chưa có tin nhắn trong phiếu này.</p>}
      {messages.map(m => <div key={m.id} className={(m.sender_role === "STUDENT") === student ? "rq-out" : "rq-in"}>
        <small>{m.sender_name} · {formatDateTime(m.created_at)}</small>
        <p>{m.body}</p>
      </div>)}
    </div>
    {open ? <form onSubmit={send} className="rq-composer">
      <textarea rows={1} aria-label="Tin nhắn" placeholder="Nhập tin nhắn…" maxLength={2000}
        disabled={busy} value={text} onChange={e => setText(e.target.value)} />
      <button className="rq-action" aria-label="Gửi tin" disabled={busy || !text.trim()}><Icon name="send" /><span>Gửi tin</span></button>
    </form> : <p className="rq-info">Phiếu đã đóng. Bạn có thể xem lại tin nhắn.</p>}
  </section>;
}
