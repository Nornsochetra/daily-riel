"use client";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useAppToday } from "@/hooks/useAppToday";
import api from "@/lib/api";
import { dashboardKeys } from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { Dashboard, EntryDraft, BudgetPreview } from "@/types/dashboard";

function requestConfig(sessionId: string, signal?: AbortSignal) {
  return { sessionId, signal };
}

export function useDashboard(sessionId: string) {
  const today = useAppToday();
  return useQuery({
    queryKey: [...dashboardKeys.all(sessionId), today],
    queryFn: async ({ signal }) =>
      (
        await api.get<ApiResponse<Dashboard>>(
          "/dashboard",
          requestConfig(sessionId, signal),
        )
      ).data.data,
  });
}

export function useStartingMoney(sessionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (input: { date: string; amountCents: string }) =>
      api.put(
        "/periods/current/starting-money",
        input,
        requestConfig(sessionId),
      ),
    onSettled: () =>
      client.invalidateQueries({ queryKey: dashboardKeys.all(sessionId) }),
  });
}

export function useEntryPreview(
  sessionId: string,
  draft: EntryDraft,
  enabled: boolean,
) {
  const today = useAppToday();
  return useQuery({
    queryKey: [...dashboardKeys.all(sessionId), "preview", today, draft],
    queryFn: async ({ signal }) =>
      (
        await api.post<ApiResponse<BudgetPreview>>(
          "/dashboard/preview",
          draft,
          requestConfig(sessionId, signal),
        )
      ).data.data,
    enabled,
    gcTime: 30000,
    retry: false,
  });
}
