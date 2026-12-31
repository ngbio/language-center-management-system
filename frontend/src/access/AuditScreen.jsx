import { useCallback, useEffect, useState } from "react";
import { authApis } from "../configs/Apis";
import { ErrorAlert, PageTitle } from "../components/AdminUi";
import { apiData, apiError, formatDateTime } from "../utils/api";

export default function AuditScreen() {
  const [rows, setRows] = useState([]);
  const [params, setParams] = useState({});
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async (before) => {
    setError("");
    setBusy(true);
    try {
      const result = apiData(await authApis().get("/admin/audit-logs", { params: { ...params, before } }));
      setRows(current => before ? [...current, ...result] : result);
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }, [params]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [load]);
  function filter(event) {
    event.preventDefault();
    const values = Object.fromEntries([...new FormData(event.currentTarget)].filter(([,v]) => v));
    for (const key of ["from","to"]) if (values[key]) values[key] = new Date(values[key]).toISOString();
    setParams(values);
  }
  return <>
    <PageTitle eyebrow="QUẢN TRỊ" title="Nhật ký thao tác" />
    <form className="panel pq-filters" onSubmit={filter}>
      <label>ID người thực hiện<input name="actorId" type="number" min="1" /></label>
      <label>ID người liên quan<input name="targetUserId" type="number" min="1" /></label>
      <label>Mã phiếu<input name="requestId" type="number" min="1" /></label>
      <label>Hành động<input name="action" placeholder="UPDATE_PERMISSIONS" /></label>
      <label>Kết quả<select name="result"><option value="">Tất cả</option><option>OK</option><option>DENIED</option><option>ERROR</option></select></label>
      <label>Từ<input type="datetime-local" name="from" /></label>
      <label>Đến<input type="datetime-local" name="to" /></label>
      <button className="primary-button" disabled={busy}>Lọc nhật ký</button>
    </form>
    <ErrorAlert message={error} />
    <div className="panel table-wrap"><table><thead><tr><th>Thời điểm</th><th>Thực hiện</th><th>Tài khoản / Phiếu</th><th>Hành động</th><th>Kết quả</th><th>Chi tiết</th></tr></thead>
      <tbody>{rows.map(r => <tr key={r.id}><td>{formatDateTime(r.happened_at)}</td><td>{r.actor_name} #{r.actor_id}</td>
        <td>{r.target_user_id || "—"} / {r.request_id || "—"}</td><td>{r.action_code}</td><td>{r.result_code}</td>
        <td className="pq-detail">{r.detail || "—"}</td></tr>)}</tbody></table>
      {!rows.length && <p>{busy ? "Đang tải…" : "Không tìm thấy thao tác."}</p>}
      {rows.length >= 50 && <button className="link-button" disabled={busy} onClick={() => load(rows.at(-1).id)}>Xem thêm</button>}
    </div>
  </>;
}
