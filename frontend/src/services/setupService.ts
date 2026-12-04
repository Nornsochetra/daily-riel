"use client";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import api from "@/lib/api";
import { dashboardKeys, setupKeys } from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { AccountSettings, Category, SettingsRequest } from "@/types/setup";

// Bind even an in-flight save to the session that opened the form.
function requestConfig(sessionId: string, signal?: AbortSignal) {
  return { sessionId, signal };
}
async function getSettings(sessionId: string, signal: AbortSignal) {
  return (
    await api.get<ApiResponse<AccountSettings>>(
      "/settings",
      requestConfig(sessionId, signal),
    )
  ).data.data;
}
async function getCategories(sessionId: string, signal: AbortSignal) {
  return (
    await api.get<ApiResponse<Category[]>>(
      "/categories",
      requestConfig(sessionId, signal),
    )
  ).data.data;
}
async function saveSettings(sessionId: string, changes: SettingsRequest) {
  return (
    await api.put<ApiResponse<AccountSettings>>(
      "/settings",
      changes,
      requestConfig(sessionId),
    )
  ).data.data;
}
export function useSettings(sessionId: string) {
  return useQuery({
    queryKey: setupKeys.settings(sessionId),
    queryFn: ({ signal }) => getSettings(sessionId, signal),
  });
}
export function useCategories(sessionId: string) {
  return useQuery({
    queryKey: setupKeys.categories(sessionId),
    queryFn: ({ signal }) => getCategories(sessionId, signal),
  });
}
export function useSaveSettings(sessionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (changes: SettingsRequest) => saveSettings(sessionId, changes),
    onSuccess: (settings) => {
      client.setQueryData(setupKeys.settings(sessionId), settings);
      return client.invalidateQueries({
        queryKey: dashboardKeys.all(sessionId),
      });
    },
  });
}
