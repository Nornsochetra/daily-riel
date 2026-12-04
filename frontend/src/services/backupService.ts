"use client";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import api from "@/lib/api";
import {
  backupKeys,
  dashboardKeys,
  expenseKeys,
  incomeKeys,
  setupKeys,
} from "@/lib/queryKeys";
import type { ApiResponse } from "@/types/api";
import type { BackupPreview } from "@/types/backup";

function upload(file: File, previewId?: string) {
  const data = new FormData();
  data.append("file", file);
  if (previewId) data.append("previewId", previewId);
  return data;
}
function config(sessionId: string, signal?: AbortSignal) {
  return { sessionId, signal, timeout: 120000 };
}
export function useBackupStatus(sessionId: string) {
  return useQuery({
    queryKey: backupKeys.status(sessionId),
    queryFn: async ({ signal }) =>
      (
        await api.get<ApiResponse<{ hasSource: boolean }>>(
          "/backup",
          config(sessionId, signal),
        )
      ).data.data,
  });
}
export function usePreviewBackup(sessionId: string) {
  return useMutation({
    mutationFn: async (file: File) =>
      (
        await api.post<ApiResponse<BackupPreview>>(
          "/backup/preview",
          upload(file),
          config(sessionId),
        )
      ).data.data,
  });
}
export function useConfirmBackup(sessionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async ({
      file,
      previewId,
    }: {
      file: File;
      previewId: string;
    }) => {
      await api.post("/backup", upload(file, previewId), config(sessionId));
    },
    onSuccess: async () => {
      client.setQueryData(backupKeys.status(sessionId), { hasSource: true });
      await Promise.all(
        [
          setupKeys.settings(sessionId),
          setupKeys.categories(sessionId),
          incomeKeys.all(sessionId),
          dashboardKeys.all(sessionId),
          expenseKeys.all(sessionId),
          expenseKeys.favourites(sessionId),
        ].map((queryKey) => client.invalidateQueries({ queryKey })),
      );
    },
  });
}
export function useDownloadSource(sessionId: string) {
  return useMutation({
    mutationFn: async () => {
      const response = await api.get<Blob>("/backup/source", {
        ...config(sessionId),
        responseType: "blob",
      });
      const url = URL.createObjectURL(response.data);
      const link = document.createElement("a");
      link.href = url;
      link.download = "moto-money-backup.json";
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    },
  });
}
