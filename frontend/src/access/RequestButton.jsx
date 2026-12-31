import { useState } from "react";
import { createPortal } from "react-dom";
import { useNavigate } from "react-router-dom";
import { Modal, ErrorAlert } from "../components/AdminUi";
import { authApis } from "../configs/Apis";
import { apiData, apiError } from "../utils/api";

export function RequestButton({ enrollment }) {
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();

  async function create() {
    setBusy(true);
    try {
      const result = await authApis().post("/students/me/enrollments/" + enrollment.id + "/transfer-requests", { reason });
      navigate("/yeu-cau-cua-toi?id=" + apiData(result).id);
    } catch (err) { setError(apiError(err)); }
    finally { setBusy(false); }
  }

  return <>
    <button type="button" onClick={() => setOpen(true)}>Yêu cầu chuyển lớp</button>
    {open && createPortal(<Modal title="Yêu cầu chuyển lớp" onClose={() => setOpen(false)}>
      <div className="pq-form">
        <strong>{enrollment.className}</strong>
        <p>Bạn vẫn học ở lớp hiện tại trong lúc chờ. Trung tâm sẽ liên hệ để sắp xếp lớp mới. Hạn thanh toán không thay đổi.</p>
        <label>Lý do (không bắt buộc)<textarea maxLength={500} value={reason} onChange={e => setReason(e.target.value)} /></label>
        <ErrorAlert message={error} />
        <button className="primary-button" disabled={busy} onClick={create}>Gửi yêu cầu</button>
      </div>
    </Modal>, document.body)}
  </>;
}
