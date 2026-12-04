"use client";
import { createContext, useContext } from "react";
import type { LoginRequest, UserResponse } from "@/types/auth";
interface AuthState {
  sessionId?: string;
  user?: UserResponse;
  isAuthenticated: boolean;
  isAdmin: boolean;
  profileFailed: boolean;
  retryProfile: () => void;
  signIn: (input: LoginRequest) => Promise<void>;
  signOut: () => Promise<void>;
  signingIn: boolean;
  signingOut: boolean;
}
export const AuthContext = createContext<AuthState | null>(null);
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth requires AuthProvider");
  return context;
}
