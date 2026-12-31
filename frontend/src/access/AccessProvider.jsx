import { useEffect, useState } from "react";
import { useLocation } from "react-router-dom";
import { authApis } from "../configs/Apis";
import { SESSION_KEYS } from "../utils/authSession";
import { apiData } from "../utils/api";
import { AccessContext } from "./useAccess";
import "./access.css";

export default function AccessProvider({ children }) {
  const { pathname } = useLocation();
  const token = localStorage.getItem(SESSION_KEYS.token);
  const role = localStorage.getItem(SESSION_KEYS.role);
  const [snapshot, setSnapshot] = useState(null);

  useEffect(() => {
    if (!token || role === "ADMIN") return;
    let timer;
    let controller;
    async function refresh() {
      clearTimeout(timer);
      controller?.abort();
      const request = new AbortController();
      controller = request;
      try {
        const data = apiData(await authApis().get("/me/permissions", { signal: request.signal }));
        if (!request.signal.aborted) setSnapshot({ ...data, token });
      } catch {
        if (!request.signal.aborted) setSnapshot(null);
      } finally {
        if (!request.signal.aborted) timer = setTimeout(refresh, 5000);
      }
    }
    refresh();
    window.addEventListener("focus", refresh);
    window.addEventListener("permission-denied", refresh);
    return () => {
      clearTimeout(timer);
      controller?.abort();
      window.removeEventListener("focus", refresh);
      window.removeEventListener("permission-denied", refresh);
    };
  }, [token, role, pathname]);

  const value = role === "ADMIN" ? { role } : snapshot?.token === token ? snapshot : null;
  return <AccessContext.Provider value={value}>{children}</AccessContext.Provider>;
}
