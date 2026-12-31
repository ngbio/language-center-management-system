import { useEffect, useState } from "react";
import { authApis, endpoints } from "../../configs/Apis";
import { apiData, apiError } from "../../utils/api";
import { Modal } from "../AdminUi";

export default function FreeCourseTeacher({ course, close }) {
  const canAssign = course.status === "ACTIVE" && course.publicationStatus === "PUBLISHED";
  const url = endpoints["course-chat-teacher"](course.id);
  const [teachers, setTeachers] = useState(null);
  const [id, setId] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  useEffect(() => {
    let active = true;
    Promise.all([authApis().get(endpoints["admin-teachers"]), authApis().get(url)])
      .then(([list, saved]) => {
        if (!active) return;
        setTeachers(apiData(list));
        setId(String(apiData(saved)?.teacherId ?? ""));
      }).catch(e => { if (active) setError(apiError(e)); });
    return () => { active = false; };
  }, [url]);

  async function save(e) {
    e.preventDefault();
    setSaving(true);
    try {
      await authApis().put(url, { teacherId: id ? Number(id) : null });
      close();
    } catch (err) {
      setError(apiError(err));
      setSaving(false);
    }
  }

  return <Modal title={"Giảng viên chat · " + course.courseName} onClose={close}>
    <form onSubmit={save} className="admin-form">
      <p>{canAssign
        ? "Chọn người trả lời học viên không cần đăng ký lớp. Giảng viên đang dạy các lớp của khóa vẫn có thể nhận tin."
        : "Chỉ có thể gỡ phân công. Hãy kích hoạt và xuất bản khóa học trước khi chọn giảng viên."}</p>
      {error && <p role="alert">{error}</p>}
      {teachers && <div className="form-grid"><label className="field-wide">Giảng viên hỗ trợ
        <select value={id} onChange={e => setId(e.target.value)}>
          <option value="">Chỉ dùng phân công theo lớp</option>
          {id && !teachers.some(t => String(t.id) === id) && <option value={id} disabled>Giảng viên đã ngừng hoạt động</option>}
          {teachers.map(t => <option disabled={!canAssign} key={t.id} value={t.id}>{t.fullName} · {t.teacherCode}</option>)}
        </select>
      </label></div>}
      <div className="modal-actions">
        <button type="button" onClick={close}>Hủy</button>
        <button type="submit" disabled={!teachers || saving || (!canAssign && Boolean(id))}>{saving ? "Đang lưu…" : "Lưu phân công"}</button>
      </div>
    </form>
  </Modal>;
}
