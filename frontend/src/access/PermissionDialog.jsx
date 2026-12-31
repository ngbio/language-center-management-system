import { useEffect, useState } from "react";
import { Modal, ErrorAlert } from "../components/AdminUi";
import { authApis } from "../configs/Apis";
import { apiData, apiError } from "../utils/api";

export default function PermissionDialog({ user, close }) {
  const [data, setData] = useState(null);
  const [selected, setSelected] = useState([]);
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const url = "/admin/users/" + user.id + "/permissions";
  useEffect(() => {
    const controller = new AbortController();
    authApis().get(url, { signal: controller.signal }).then((response) => {
      const value = apiData(response);
      setData(value);
      setSelected(value.permissions);
    }).catch((err) => { if (!controller.signal.aborted) setError(apiError(err)); });
    return () => controller.abort();
  }, [url]);

  const changes = data?.catalog.filter(({ code }) => selected.includes(code) !== data.permissions.includes(code)) || [];
  function toggle(item) {
    const next = new Set(selected);
    if (next.delete(item.code)) {
      data.catalog.filter(other => other.requires === item.code).forEach(other => next.delete(other.code));
    } else {
      next.add(item.code);
      if (item.requires) next.add(item.requires);
    }
    setSelected([...next]);
  }

  async function save() {
    setBusy(true);
    try {
      await authApis().put(url, { version: data.version, permissions: selected, reason: reason.trim() });
      close();
    } catch (err) {
      setError(apiError(err));
    } finally {
      setBusy(false);
    }
  }

  return <Modal title={"Phân quyền · " + user.fullName} onClose={close}>
    <div className="pq-form">
      <p>#{user.id} · {user.email} · {user.roleName}</p>
      <ErrorAlert message={error} />
      {!data && !error && <p>Đang tải quyền…</p>}
      {data && <>
        <small>Chọn quyền thao tác sẽ bật quyền xem cần thiết. Bỏ quyền xem sẽ gỡ các quyền phụ thuộc.</small>
        <div className="pq-checks">{data.catalog.map(item =>
          <label key={item.code}><input type="checkbox" checked={selected.includes(item.code)}
            disabled={busy} onChange={() => toggle(item)} />{item.label}</label>)}</div>
        <button className="link-button" disabled={busy} onClick={() => setSelected(data.catalog.map(item => item.code))}>Khôi phục quyền mặc định</button>
        {changes.length > 0 && <>
          <strong>Thay đổi sẽ có hiệu lực ngay</strong>
          {changes.map(item => <div key={item.code}>{selected.includes(item.code) ? "Cấp lại" : "Thu hồi"} · {item.label}</div>)}
          <label>Lý do thay đổi<textarea maxLength={500} value={reason} onChange={e => setReason(e.target.value)} /></label>
        </>}
        <button className="primary-button" disabled={!changes.length || !reason.trim() || busy}
          onClick={save}>{busy ? "Đang lưu…" : "Xác nhận lưu quyền"}</button>
      </>}
    </div>
  </Modal>;
}
