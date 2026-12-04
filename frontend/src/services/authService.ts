"use client";
import { useMutation, useQuery } from "@tanstack/react-query";
import api from "@/lib/api";
import { authKeys } from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { LoginRequest, TokenResponse, UserResponse } from "@/types/auth";

export async function login(input: LoginRequest) {
  return (await api.post<ApiResponse<TokenResponse>>("/auth/login", input)).data
    .data;
}
export async function getMe(signal?: AbortSignal) {
  return (await api.get<ApiResponse<UserResponse>>("/auth/me", { signal })).data
    .data;
}
export async function logout() {
  await api.post("/auth/logout");
}

export function useLogin() {
  return useMutation({ mutationFn: login });
}
export function useMe(sessionId?: string) {
  return useQuery({
    queryKey: authKeys.me(sessionId),
    queryFn: ({ signal }) => getMe(signal),
    enabled: !!sessionId,
  });
}
export function useLogout() {
  return useMutation({ mutationFn: logout });
}
