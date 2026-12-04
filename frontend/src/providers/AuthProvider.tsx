"use client";
import {
  useEffect,
  useMemo,
  useSyncExternalStore,
  type ReactNode,
} from "react";
import { useRouter } from "next/navigation";
import { useQueryClient } from "@tanstack/react-query";
import { AuthContext } from "@/hooks/useAuth";
import {
  clearAuth,
  readSession,
  rememberUser,
  sessionSnapshot,
  startSession,
  subscribeAuth,
  tokenClaims,
} from "@/lib/auth";
import { useLogin, useLogout, useMe } from "@/services/authService";
export default function AuthProvider({ children }: { children: ReactNode }) {
  const raw = useSyncExternalStore(subscribeAuth, sessionSnapshot, () => null);
  const session = useMemo(() => readSession(raw), [raw]);
  const id = session?.id;
  const me = useMe(id);
  const login = useLogin();
  const logout = useLogout();
  const router = useRouter();
  const client = useQueryClient();
  useEffect(() => {
    if (id && me.data) rememberUser(id, me.data);
  }, [id, me.data]);

  async function signIn(input: Parameters<typeof login.mutateAsync>[0]) {
    const tokens = await login.mutateAsync(input);
    client.clear();
    startSession(tokens);
    router.replace("/dashboard");
  }
  async function signOut() {
    if (!id) return;
    try {
      await logout.mutateAsync();
    } catch {
      /* Local sign-out also works when the API is offline. */
    } finally {
      if (readSession()?.id === id) {
        clearAuth(id);
        client.clear();
        router.replace("/login");
      }
    }
  }
  return (
    <AuthContext.Provider
      value={{
        sessionId: id,
        user: me.data,
        isAuthenticated: !!session,
        isAdmin: !!session && tokenClaims(session.accessToken).role === "ADMIN",
        profileFailed: me.isError,
        retryProfile: () => {
          void me.refetch();
        },
        signIn,
        signOut,
        signingIn: login.isPending,
        signingOut: logout.isPending,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
