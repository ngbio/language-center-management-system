import { useCallback, useEffect, useState } from "react";
import { authApis, endpoints } from "../../configs/Apis";
import {
  EmptyState,
  ErrorAlert,
  LoadingRows,
  Modal,
  PageTitle,
  StatusBadge,
} from "../../components/AdminUi";
import { apiData, apiError, formatDate } from "../../utils/api";
import useDebouncedValue from "../../hooks/useDebouncedValue";
import PermissionDialog from "../../access/PermissionDialog";

const statuses = ["ACTIVE", "INACTIVE", "LOCKED"];
const emptyAccountForm = {
  username: "",
  password: "",
  fullName: "",
  email: "",
  phoneNumber: "",
  address: "",
  roleCode: "CONSULTANT",
};

export default function UsersScreen() {
  const [permissionUser, setPermissionUser] = useState(null);
  const [result, setResult] = useState({
    content: [],
    page: 0,
    totalPages: 0,
    totalElements: 0,
  });
  const [filters, setFilters] = useState({
    keyword: "",
    roleCode: "",
    status: "",
  });
  const debouncedKeyword = useDebouncedValue(filters.keyword);
  const [selected, setSelected] = useState(null);
  const [sorting, setSorting] = useState("createdAt:desc");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [accountForm, setAccountForm] = useState(null);
  const [savingAccount, setSavingAccount] = useState(false);

  const load = useCallback(
    async (page = 0) => {
      setLoading(true);
      setError("");
      try {
        const [sort, direction] = sorting.split(":");
        setResult(
          apiData(
            await authApis().get(endpoints["admin-users"], {
              params: {
                keyword: debouncedKeyword || undefined,
                roleCode: filters.roleCode || undefined,
                status: filters.status || undefined,
                page,
                size: 10,
                sort,
                direction,
              },
            }),
          ),
        );
      } catch (requestError) {
        setError(apiError(requestError));
      } finally {
        setLoading(false);
      }
    },
    [debouncedKeyword, filters.roleCode, filters.status, sorting],
  );

  useEffect(() => {
    // Fetch lại người dùng khi bộ lọc thay đổi.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    load(0);
  }, [load]);

  const view = async (id) => {
    try {
      setSelected(
        apiData(await authApis().get(endpoints["admin-user-details"](id))),
      );
    } catch (requestError) {
      setError(apiError(requestError));
    }
  };

  const changeStatus = async (status) => {
    try {
      await authApis().patch(endpoints["change-user-status"](selected.id), {
        status,
      });
      setSelected(null);
      load(result.page);
    } catch (requestError) {
      setError(apiError(requestError));
    }
  };

  const createAccount = async (event) => {
    event.preventDefault();
    setSavingAccount(true);
    setError("");
    try {
      const payload = { ...accountForm };
      if (payload.roleCode === "CONSULTANT") delete payload.password;
      await authApis().post(endpoints["admin-create-user"], payload);
      setAccountForm(null);
      await load(0);
    } catch (requestError) {
      setError(apiError(requestError));
    } finally {
      setSavingAccount(false);
    }
  };

  return (
    <>
      <PageTitle
        eyebrow="QUẢN TRỊ & PHÂN QUYỀN"
        title="Người dùng"
        description={`${result.totalElements || 0} tài khoản trong hệ thống`}
        action={
          <button
            className="primary-button"
            type="button"
            onClick={() => setAccountForm({ ...emptyAccountForm })}
          >
            Thêm Admin / Tư vấn viên
          </button>
        }
      />
      <ErrorAlert message={error} />
      <section className="panel table-panel">
        <div className="toolbar">
          <div className="search-box">
            ⌕
            <input
              placeholder="Tìm tên, email, username..."
              value={filters.keyword}
              onChange={(e) =>
                setFilters({ ...filters, keyword: e.target.value })
              }
            />
          </div>
          <select
            value={filters.roleCode}
            onChange={(e) =>
              setFilters({ ...filters, roleCode: e.target.value })
            }
          >
            <option value="">Tất cả vai trò</option>
            <option value="ADMIN">Quản trị viên</option>
            <option value="CONSULTANT">Nhân viên</option>
            <option value="TEACHER">Giảng viên</option>
            <option value="STUDENT">Học viên</option>
          </select>
          <select value={sorting} onChange={(event) => setSorting(event.target.value)}>
            <option value="createdAt:desc">Mới tạo gần đây</option>
            <option value="createdAt:asc">Cũ nhất</option>
            <option value="fullName:asc">Tên A–Z</option>
            <option value="fullName:desc">Tên Z–A</option>
            <option value="email:asc">Email A–Z</option>
          </select>
          <select
            value={filters.status}
            onChange={(e) => setFilters({ ...filters, status: e.target.value })}
          >
            <option value="">Tất cả trạng thái</option>
            {statuses.map((value) => (
              <option key={value}>{value}</option>
            ))}
          </select>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Người dùng</th>
                <th>Liên hệ</th>
                <th>Vai trò</th>
                <th>Trạng thái</th>
                <th>Ngày tạo</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <LoadingRows columns={6} />
              ) : (
                result.content.map((user) => (
                  <tr key={user.id}>
                    <td>
                      <div className="person-cell">
                        <span className="avatar">
                          {user.fullName?.charAt(0)}
                        </span>
                        <div>
                          <strong>{user.fullName}</strong>
                          <small>@{user.username}</small>
                        </div>
                      </div>
                    </td>
                    <td>
                      <strong className="regular">{user.email}</strong>
                      <small>{user.phoneNumber || "Chưa có SĐT"}</small>
                    </td>
                    <td>{user.roleName}</td>
                    <td>
                      <StatusBadge value={user.status} />
                    </td>
                    <td>{formatDate(user.createdAt)}</td>
                    <td>
                      {["CONSULTANT","TEACHER","STUDENT"].includes(user.roleCode) &&
                        <button type="button" className="link-button" onClick={() => setPermissionUser(user)}>Phân quyền</button>}
                      <button
                        className="link-button"
                        onClick={() => view(user.id)}
                      >
                        Chi tiết →
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
          {!loading && !result.content.length && <EmptyState />}
        </div>
        <div className="pagination">
          <span>
            Trang {result.page + 1} / {Math.max(result.totalPages, 1)}
          </span>
          <div>
            <button
              disabled={result.page === 0}
              onClick={() => load(result.page - 1)}
            >
              ←
            </button>
            <button
              disabled={result.page + 1 >= result.totalPages}
              onClick={() => load(result.page + 1)}
            >
              →
            </button>
          </div>
        </div>
      </section>
      {selected && (
        <Modal title="Chi tiết người dùng" onClose={() => setSelected(null)}>
          <div className="detail-grid">
            <span>
              Họ tên<strong>{selected.fullName}</strong>
            </span>
            <span>
              Email<strong>{selected.email}</strong>
            </span>
            <span>
              Username<strong>{selected.username}</strong>
            </span>
            <span>
              Vai trò<strong>{selected.roleName}</strong>
            </span>
            <span>
              Điện thoại<strong>{selected.phoneNumber || "—"}</strong>
            </span>
            <span>
              Địa chỉ<strong>{selected.address || "—"}</strong>
            </span>
          </div>
          <div className="modal-actions">
            <select
              value={selected.status}
              onChange={(e) =>
                setSelected({ ...selected, status: e.target.value })
              }
            >
              {statuses.map((value) => (
                <option key={value}>{value}</option>
              ))}
            </select>
            <button
              className="primary-button"
              onClick={() => changeStatus(selected.status)}
            >
              Cập nhật trạng thái
            </button>
          </div>
        </Modal>
      )}
      {permissionUser && <PermissionDialog user={permissionUser} close={() => setPermissionUser(null)} />}
      {accountForm && (
        <Modal title="Tạo tài khoản nội bộ" onClose={() => setAccountForm(null)}>
          <form onSubmit={createAccount}>
            <div className="form-grid">
              <label>
                Vai trò
                <select
                  value={accountForm.roleCode}
                  onChange={(event) => setAccountForm({ ...accountForm, roleCode: event.target.value, password: "" })}
                >
                  <option value="CONSULTANT">Nhân viên tư vấn</option>
                  <option value="ADMIN">Quản trị viên</option>
                </select>
              </label>
              <label>
                Họ tên
                <input required maxLength="150" value={accountForm.fullName} onChange={(event) => setAccountForm({ ...accountForm, fullName: event.target.value })} />
              </label>
              <label>
                Tên đăng nhập
                <input required maxLength="100" value={accountForm.username} onChange={(event) => setAccountForm({ ...accountForm, username: event.target.value })} />
              </label>
              <label>
                Email
                <input required type="email" maxLength="150" value={accountForm.email} onChange={(event) => setAccountForm({ ...accountForm, email: event.target.value })} />
              </label>
              {accountForm.roleCode === "ADMIN" && (
                <label>
                  Mật khẩu ban đầu
                  <input required type="password" autoComplete="new-password" minLength="8" maxLength="100"
                    value={accountForm.password}
                    onChange={(event) => setAccountForm({ ...accountForm, password: event.target.value })} />
                </label>
              )}
              <label>
                Số điện thoại
                <input pattern="0[0-9]{9}" value={accountForm.phoneNumber} onChange={(event) => setAccountForm({ ...accountForm, phoneNumber: event.target.value })} />
              </label>
              <label>
                Địa chỉ
                <input maxLength="255" value={accountForm.address} onChange={(event) => setAccountForm({ ...accountForm, address: event.target.value })} />
              </label>
            </div>
            <p className="form-note">
              {accountForm.roleCode === "ADMIN"
                ? "Mật khẩu cần có 8–100 ký tự, gồm chữ thường, chữ số và ký tự đặc biệt."
                : "Hệ thống tự đặt mật khẩu ban đầu cho nhân viên. Hãy nhắc nhân viên đổi mật khẩu khi đăng nhập lần đầu."}
            </p>
            <div className="modal-actions">
              <button className="secondary-button" type="button" onClick={() => setAccountForm(null)}>Hủy</button>
              <button className="primary-button" disabled={savingAccount}>{savingAccount ? "Đang tạo..." : "Tạo tài khoản"}</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
