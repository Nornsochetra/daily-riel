import axios, { CanceledError, type InternalAxiosRequestConfig } from "axios";
import {
  clearAuth,
  readSession,
  rotateSession,
  tokenClaims,
  type Session,
} from "@/lib/auth";
import { withBasePath } from "@/lib/utils";
import type { ApiFailure, ApiResponse } from "@/types/api";
import type { TokenResponse } from "@/types/auth";

const api = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api/v1",
  timeout: 15000,
});
type AuthRequest = InternalAxiosRequestConfig & {
  sessionId?: string;
  sentToken?: string;
  retried?: boolean;
};
const isPublic = (url?: string) =>
  url === "/auth/login" || url === "/auth/refresh";
let pending: { sessionId: string; promise: Promise<void> } | undefined;

function expire(session: Session) {
  if (readSession()?.id !== session.id) return;
  clearAuth(session.id);
  if (typeof window !== "undefined")
    window.location.replace(withBasePath("/login"));
}

function refresh(session: Session): Promise<void> {
  if (pending?.sessionId === session.id) return pending.promise;
  async function rotate() {
    const current = readSession();
    if (current?.id !== session.id) throw new CanceledError("Session changed");
    if (current.accessToken !== session.accessToken) return;
    try {
      const res = await api.post<ApiResponse<TokenResponse>>("/auth/refresh", {
        refreshToken: current.refreshToken,
      });
      rotateSession(current, res.data.data);
    } catch (error) {
      if (readSession()?.refreshToken !== current.refreshToken) return;
      if (axios.isAxiosError(error) && error.response?.status === 401)
        expire(current);
      throw error;
    }
  }
  // The API rotates refresh tokens. Serialize renewal across tabs where Web Locks are available.
  const work =
    typeof navigator !== "undefined" && navigator.locks
      ? navigator.locks.request("daily-riel-refresh", rotate)
      : rotate();
  const promise = Promise.resolve(work).finally(() => {
    if (pending?.promise === promise) pending = undefined;
  });
  pending = { sessionId: session.id, promise };
  return promise;
}

api.interceptors.request.use(async (config: AuthRequest) => {
  if (isPublic(config.url)) return config;
  const session = readSession();
  if (!session || (config.sessionId && config.sessionId !== session.id))
    throw new CanceledError("Session ended");
  config.sessionId = session.id;
  if (
    !config.retried &&
    (tokenClaims(session.accessToken).exp ?? 0) <= Date.now() / 1000 + 10
  )
    await refresh(session);
  const current = readSession();
  if (current?.id !== session.id) throw new CanceledError("Session changed");
  config.sentToken = current.accessToken;
  config.headers.set("Authorization", "Bearer " + current.accessToken);
  return config;
});

api.interceptors.response.use(undefined, async (error: unknown) => {
  if (
    !axios.isAxiosError<ApiFailure>(error) ||
    error.response?.data?.status?.code !== "UNAUTHORIZED"
  )
    throw error;
  const config = error.config as AuthRequest | undefined;
  const current = readSession();
  if (
    !config ||
    isPublic(config.url) ||
    !current ||
    config.sessionId !== current.id
  )
    throw error;
  if (config.retried) {
    expire(current);
    throw error;
  }
  config.retried = true;
  if (config.sentToken === current.accessToken) await refresh(current);
  return api.request(config);
});

export default api;
