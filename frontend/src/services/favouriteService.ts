"use client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import api from "@/lib/api";
import { expenseKeys } from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { Favourite, FavouriteInput } from "@/types/expense";

export function useFavourites(sessionId: string) {
  return useQuery({
    queryKey: expenseKeys.favourites(sessionId),
    queryFn: async ({ signal }) => {
      const config = { sessionId, signal };
      return (await api.get<ApiResponse<Favourite[]>>("/favourites", config))
        .data.data;
    },
  });
}
type Action =
  | { kind: "add"; input: FavouriteInput }
  | { kind: "edit"; id: number; input: FavouriteInput }
  | { kind: "delete"; id: number }
  | { kind: "order"; ids: number[] };
export function useChangeFavourite(sessionId: string) {
  const client = useQueryClient();
  const key = expenseKeys.favourites(sessionId);
  return useMutation({
    mutationFn: async (action: Action) => {
      const config = {
        sessionId,
        headers: { "Content-Type": "application/json" },
      };
      switch (action.kind) {
        case "add":
          await api.post("/favourites", action.input, config);
          break;
        case "edit":
          await api.put("/favourites/" + action.id, action.input, config);
          break;
        case "delete":
          await api.delete("/favourites/" + action.id, config);
          break;
        case "order":
          await api.put("/favourites/order", { ids: action.ids }, config);
          break;
      }
    },
    onSettled: () => client.invalidateQueries({ queryKey: key }),
  });
}
