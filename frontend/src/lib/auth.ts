import type { TokenResponse, UserResponse } from "@/types/auth";

const storageKey = "daily-riel.auth";
const changed = "daily-riel:auth-changed";

export interface Session {
  id: string;
  accessToken: string;
  refreshToken: string;
  user?: UserResponse;
}

export function sessionSnapshot(): string | null {
  return typeof window === "undefined"
    ? null
    : window.localStorage.getItem(storageKey);
}

export function readSession(raw = sessionSnapshot()): Session | null {
  if (!raw) return null;
  try {
    const value = JSON.parse(raw);
    return typeof value?.id === "string" &&
      typeof value.accessToken === "string" &&
      typeof value.refreshToken === "string"
      ? value
      : null;
  } catch {
    return null;
  }
}

export function subscribeAuth(listener: () => void) {
  const storage = (event: StorageEvent) => {
    if (event.key === storageKey || event.key === null) listener();
  };
  window.addEventListener("storage", storage);
  window.addEventListener(changed, listener);
  return () => {
    window.removeEventListener("storage", storage);
    window.removeEventListener(changed, listener);
  };
}

function persist(session: Session | null) {
  if (typeof window === "undefined") return;
  if (session) window.localStorage.setItem(storageKey, JSON.stringify(session));
  else window.localStorage.removeItem(storageKey);
  window.dispatchEvent(new Event(changed));
}

export function startSession(tokens: TokenResponse) {
  persist({
    id: crypto.randomUUID(),
    accessToken: tokens.accessToken,
    refreshToken: tokens.refreshToken,
  });
}

export function rotateSession(previous: Session, tokens: TokenResponse) {
  const current = readSession();
  if (
    current?.id === previous.id &&
    current.refreshToken === previous.refreshToken
  ) {
    persist({
      ...current,
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
    });
  }
}

export function rememberUser(id: string, user: UserResponse) {
  const current = readSession();
  if (
    current?.id === id &&
    JSON.stringify(current.user) !== JSON.stringify(user)
  ) {
    persist({ ...current, user });
  }
}

export function clearAuth(id: string) {
  if (readSession()?.id === id) persist(null);
}

// Claims only guide refresh timing and UI. The Spring API validates the signature and access.
export function tokenClaims(token: string): { exp?: number; role?: string } {
  try {
    const payload = token
      .split(".")[1]
      .replaceAll("-", "+")
      .replaceAll("_", "/");
    return JSON.parse(atob(payload)) ?? {};
  } catch {
    return {};
  }
}
