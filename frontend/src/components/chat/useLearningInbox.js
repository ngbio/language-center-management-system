import { useEffect, useState } from "react";
import { authApis, endpoints } from "../../configs/Apis";
import { apiData, apiError } from "../../utils/api";

export function useLearningInbox(token) {
  const [state, setState] = useState(null);
  useEffect(() => {
    if (!token) return;
    let timer;
    let request;
    async function refresh() {
      clearTimeout(timer);
      request?.abort();
      if (document.hidden) return;
      const controller = new AbortController();
      request = controller;
      try {
        const result = apiData(await authApis().get(endpoints["chat-inbox"], { signal: controller.signal }));
        if (!controller.signal.aborted) {
          setState({ token, rooms: Array.isArray(result) ? result : [] });
        }
      } catch (error) {
        if (!controller.signal.aborted) setState({ token, rooms: [], error: apiError(error) });
      } finally {
        if (!controller.signal.aborted) timer = setTimeout(refresh, 20000);
      }
    }
    refresh();
    window.addEventListener("learning-chat-update", refresh);
    document.addEventListener("visibilitychange", refresh);
    return () => {
      clearTimeout(timer);
      request?.abort();
      window.removeEventListener("learning-chat-update", refresh);
      document.removeEventListener("visibilitychange", refresh);
    };
  }, [token]);
  return state?.token === token ? state : { rooms: [], loading: true };
}
