import { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { useNavigate } from "react-router-dom";
import { Modal, ErrorAlert } from "../components/AdminUi";
import { authApis } from "../configs/Apis";
import { apiData, apiError, formatDate, formatMoney } from "../utils/api";

export function RequestButton({ enrollment }) {
  const [open, setOpen] = useState(false);
  return <>
    <button type="button" onClick={() => setOpen(true)}>Yêu cầu chuyển lớp</button>
    {open && createPortal(<TransferForm enrollment={enrollment} close={() => setOpen(false)} />, document.body)}
  </>;
}

function TransferForm({ enrollment, close }) {
  const [options, setOptions] = useState(null);
  const [target, setTarget] = useState("");
  const selected = options?.find(item => String(item.id) === target);
  const base = "/students/me/enrollments/" + enrollment.id;
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();
    authApis().get(base + "/transfer-options", { signal: controller.signal })
      .then(response => setOptions(apiData(response)))
      .catch(err => { if (!controller.signal.aborted) setError(apiError(err)); });
    return () => controller.abort();
  }, [base]);

  async function create() {
    setBusy(true);
    try {
      const result = await authApis().post(base + "/transfer-requests", { targetCourseClassId: selected.id, reason: reason.trim() });
      navigate("/yeu-cau-cua-toi?id=" + apiData(result).id);
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }

  return <Modal title="Yêu cầu chuyển lớp" onClose={() => !busy && close()}>
    <div className="pq-form">
      <strong>Lớp hiện tại · {enrollment.className}</strong>
      {!options && !error && <p role="status">Đang tìm lớp phù hợp…</p>}
      {options?.length === 0 && <p role="status">Hiện chưa có lớp phù hợp trong cùng khóa học.</p>}
      {options?.length > 0 && <>
        <label>Lớp muốn chuyển
          <select disabled={busy} value={target} onChange={e => setTarget(e.target.value)}>
            <option value="">Chọn lớp mới</option>
            {options.map(item => <option key={item.id} value={item.id}>
              {item.code} · {item.name} · {formatDate(item.startDate)}
            </option>)}
          </select>
        </label>
        {selected && <p>{selected.schedule.map(slot =>
          (slot.day_of_week === 7 ? "Chủ nhật" : "Thứ " + (slot.day_of_week + 1)) + " " +
          slot.start_time.slice(0, 5) + "–" + slot.end_time.slice(0, 5)
        ).join(" · ") || "Chưa có lịch học"}</p>}
        <p>Bạn vẫn ở lớp hiện tại cho đến khi được duyệt. Phiếu không giữ chỗ ở lớp mới.
          Học phí đã thanh toán được giữ nguyên{enrollment.amountDue != null && " (" + formatMoney(enrollment.amountDue) + ")"}.</p>
        <label>Lý do (không bắt buộc)<textarea disabled={busy} maxLength={500} value={reason} onChange={e => setReason(e.target.value)} /></label>
        <button type="button" className="primary-button" disabled={busy || !selected} onClick={create}>Gửi yêu cầu</button>
      </>}
      <ErrorAlert message={error} />
    </div>
  </Modal>;
}
