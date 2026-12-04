"use client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import api from "@/lib/api";
import { dashboardKeys, expenseKeys } from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { ExpenseEntry, ExpenseInput, ExpenseMonth } from "@/types/expense";

export function useExpenseMonth(sessionId: string, month: string) {
  return useQuery({
    queryKey: expenseKeys.month(sessionId, month),
    queryFn: async ({ signal }) => {
      const config = { sessionId, signal, params: { month } };
      return (await api.get<ApiResponse<ExpenseMonth>>("/expenses", config))
        .data.data;
    },
  });
}

type Change =
  | { kind: "add"; input: ExpenseInput; requestId: string }
  | { kind: "edit"; id: number; input: ExpenseInput }
  | { kind: "favourite"; id: number; requestId: string }
  | { kind: "delete" | "restore"; id: number };
async function changeExpense(
  sessionId: string,
  change: Change,
): Promise<ExpenseEntry | null> {
  const config = { sessionId, headers: { "Content-Type": "application/json" } };
  switch (change.kind) {
    case "add":
      return (
        await api.post<ApiResponse<ExpenseEntry>>(
          "/expenses",
          { ...change.input, requestId: change.requestId },
          config,
        )
      ).data.data;
    case "edit":
      return (
        await api.put<ApiResponse<ExpenseEntry>>(
          "/expenses/" + change.id,
          change.input,
          config,
        )
      ).data.data;
    case "favourite":
      return (
        await api.post<ApiResponse<ExpenseEntry>>(
          "/expenses/from-favourite/" + change.id,
          { requestId: change.requestId },
          config,
        )
      ).data.data;
    case "delete":
      await api.delete("/expenses/" + change.id, config);
      return null;
    case "restore":
      return (
        await api.post<ApiResponse<ExpenseEntry>>(
          "/expenses/" + change.id + "/restore",
          {},
          config,
        )
      ).data.data;
  }
}
export function useChangeExpense(sessionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (change: Change) => changeExpense(sessionId, change),
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: expenseKeys.all(sessionId) }),
        client.invalidateQueries({ queryKey: dashboardKeys.all(sessionId) }),
      ]),
  });
}
