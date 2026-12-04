"use client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import api from "@/lib/api";
import { dashboardKeys, incomeKeys } from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { IncomeEntry, IncomeInput, IncomeMonth } from "@/types/income";

export function useIncomeMonth(sessionId: string, month: string) {
  return useQuery({
    queryKey: incomeKeys.month(sessionId, month),
    queryFn: async ({ signal }) => {
      const config = { sessionId, signal, params: { month } };
      return (await api.get<ApiResponse<IncomeMonth>>("/incomes", config)).data
        .data;
    },
  });
}

type Change =
  | { kind: "add"; input: IncomeInput; requestId: string }
  | { kind: "edit"; id: number; input: IncomeInput }
  | { kind: "salary"; requestId: string }
  | { kind: "delete" | "restore"; id: number };
async function changeIncome(
  sessionId: string,
  change: Change,
): Promise<IncomeEntry | null> {
  const config = { sessionId, headers: { "Content-Type": "application/json" } };
  switch (change.kind) {
    case "add":
      return (
        await api.post<ApiResponse<IncomeEntry>>(
          "/incomes",
          { ...change.input, requestId: change.requestId },
          config,
        )
      ).data.data;
    case "edit":
      return (
        await api.put<ApiResponse<IncomeEntry>>(
          "/incomes/" + change.id,
          change.input,
          config,
        )
      ).data.data;
    case "salary":
      return (
        await api.post<ApiResponse<IncomeEntry>>(
          "/incomes/salary",
          { requestId: change.requestId },
          config,
        )
      ).data.data;
    case "delete":
      await api.delete("/incomes/" + change.id, config);
      return null;
    case "restore":
      return (
        await api.post<ApiResponse<IncomeEntry>>(
          "/incomes/" + change.id + "/restore",
          {},
          config,
        )
      ).data.data;
  }
}
export function useChangeIncome(sessionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (change: Change) => changeIncome(sessionId, change),
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: incomeKeys.all(sessionId) }),
        client.invalidateQueries({ queryKey: dashboardKeys.all(sessionId) }),
      ]),
  });
}
