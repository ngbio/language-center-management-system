import { createContext, useContext } from "react";

export const AccessContext = createContext(null);

export function useAccess() {
  const state = useContext(AccessContext);
  return (code) => state?.role === "ADMIN" || state?.permissions?.includes(code) || false;
}
