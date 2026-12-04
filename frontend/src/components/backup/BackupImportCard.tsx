"use client";
import { useState } from "react";
import { FileInput, Download } from "lucide-react";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Modal } from "@/components/ui/Modal";
import { useT } from "@/i18n/useT";
import { getApiErrorCode, getApiErrorMessage } from "@/lib/apiError";
import {
  useBackupStatus,
  usePreviewBackup,
  useConfirmBackup,
  useDownloadSource,
} from "@/services/backupService";
import type { BackupPreview } from "@/types/backup";
import { BackupSummary } from "@/components/backup/BackupSummary";

export function BackupImportCard({
  sessionId,
  onImported,
}: {
  sessionId: string;
  onImported: () => void;
}) {
  const t = useT();
  const status = useBackupStatus(sessionId);
  const download = useDownloadSource(sessionId);
  const [open, setOpen] = useState(false);
  const [done, setDone] = useState(false);
  return (
    <Card className="mt-6">
      <h2 className="text-lg font-semibold">{t("backup.title")}</h2>
      <div className="mt-4 flex flex-wrap gap-2">
        <Button
          variant="outline"
          onClick={() => {
            setOpen(true);
            setDone(false);
          }}
        >
          <FileInput size={16} />
          {t("backup.open")}
        </Button>
        {status.data?.hasSource && (
          <Button
            variant="ghost"
            loading={download.isPending}
            onClick={() => download.mutate()}
          >
            <Download size={16} />
            {t("backup.download")}
          </Button>
        )}
      </div>
      {status.isError && (
        <Button variant="ghost" onClick={() => void status.refetch()}>
          {t("common.retry")}
        </Button>
      )}
      {download.isError && (
        <p className="field-error" role="alert">
          {t("common.error")}
        </p>
      )}
      {done && (
        <p role="status" className="mt-3 text-sm text-primary-700">
          {t("backup.done")}
        </p>
      )}
      {open && (
        <ImportDialog
          sessionId={sessionId}
          onClose={() => setOpen(false)}
          onImported={() => {
            setOpen(false);
            setDone(true);
            onImported();
          }}
        />
      )}
    </Card>
  );
}
function ImportDialog({
  sessionId,
  onClose,
  onImported,
}: {
  sessionId: string;
  onClose: () => void;
  onImported: () => void;
}) {
  const t = useT();
  const [file, setFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<BackupPreview | null>(null);
  const [error, setError] = useState("");
  const read = usePreviewBackup(sessionId);
  const apply = useConfirmBackup(sessionId);
  const busy = read.isPending || apply.isPending;
  function select(next: File | null) {
    setPreview(null);
    setFile(next);
    setError(next && next.size > 16 * 1024 * 1024 ? t("backup.large") : "");
  }
  async function inspect() {
    if (!file || busy) return;
    setError("");
    try {
      setPreview(await read.mutateAsync(file));
    } catch (e) {
      setPreview(null);
      setError(
        getApiErrorCode(e) === "NEWER_BACKUP"
          ? t("backup.newer")
          : getApiErrorMessage(e, t("common.error")),
      );
    }
  }
  async function confirm() {
    if (!file || !preview || busy) return;
    setError("");
    try {
      await apply.mutateAsync({ file, previewId: preview.previewId });
      onImported();
    } catch (e) {
      if (getApiErrorCode(e) === "BACKUP_PREVIEW_CHANGED") {
        setPreview(null);
        setError(t("backup.changed"));
      } else setError(getApiErrorMessage(e, t("common.error")));
    }
  }
  return (
    <Modal
      title={t("backup.open")}
      closeLabel={t("common.close")}
      onClose={() => {
        if (!busy) onClose();
      }}
      className="max-w-lg"
    >
      <div className="space-y-4">
        <p className="text-sm text-slate-600">{t("backup.hint")}</p>
        <div>
          <label htmlFor="backup-file" className="field-label">
            {t("backup.file")}
          </label>
          <input
            id="backup-file"
            type="file"
            accept=".json,application/json"
            disabled={busy}
            className="w-full rounded-lg border border-slate-300 p-2 text-sm"
            onChange={(e) => select(e.target.files?.[0] ?? null)}
          />
        </div>
        {preview && <BackupSummary preview={preview} />}
        {error && (
          <p role="alert" className="field-error">
            {error}
          </p>
        )}
        <div className="flex flex-wrap justify-end gap-2 border-t border-slate-200 pt-4">
          <Button variant="outline" disabled={busy} onClick={onClose}>
            {t("setup.cancel")}
          </Button>
          {preview ? (
            <Button
              className="bg-red-700 hover:bg-red-800"
              loading={apply.isPending}
              onClick={confirm}
            >
              {t("backup.confirm")}
            </Button>
          ) : (
            <Button
              disabled={!file || file.size > 16 * 1024 * 1024}
              loading={read.isPending}
              onClick={inspect}
            >
              {t("backup.preview")}
            </Button>
          )}
        </div>
      </div>
    </Modal>
  );
}
