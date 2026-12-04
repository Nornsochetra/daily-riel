"use client";
import { useEffect, useState } from "react";
import { useT } from "@/i18n/useT";
import { dollars } from "@/lib/money";
import { useEntryPreview } from "@/services/dashboardService";
import type { EntryDraft } from "@/types/dashboard";
export function BudgetPreviewLine({
  sessionId,
  draft,
}: {
  sessionId: string;
  draft: EntryDraft;
}) {
  const t = useT();
  const serialized = JSON.stringify(draft);
  const [ready, setReady] = useState("");
  useEffect(() => {
    const timer = setTimeout(() => setReady(serialized), 200);
    return () => clearTimeout(timer);
  }, [serialized]);
  const preview = useEntryPreview(sessionId, draft, ready === serialized);
  if (ready !== serialized || !preview.data) return null;
  const { beforeCents, afterCents } = preview.data;
  return (
    <p
      aria-live="polite"
      className="mt-5 rounded-lg bg-slate-50 px-3 py-2 text-sm tabular-nums"
    >
      {beforeCents === afterCents ? (
        t("budget.unchanged")
      ) : (
        <>
          {t("budget.left")} {dollars(beforeCents)} →{" "}
          <strong
            className={
              BigInt(afterCents) > BigInt(beforeCents)
                ? "text-emerald-700"
                : "text-amber-800"
            }
          >
            {dollars(afterCents)}
          </strong>
        </>
      )}
    </p>
  );
}
