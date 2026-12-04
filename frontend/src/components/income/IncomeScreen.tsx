"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { Plus, Wallet } from "lucide-react";
import { useT } from "@/i18n/useT";
import { useAuth } from "@/hooks/useAuth";
import { MonthPicker } from "@/components/ledger/MonthPicker";
import { useToast } from "@/hooks/useToast";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { PageSkeleton } from "@/components/layout/PageSkeleton";
import { IncomeDialog } from "@/components/income/IncomeDialog";
import { IncomeEntries } from "@/components/income/IncomeEntries";
import { getAppDate } from "@/lib/appTime";
import { getApiErrorMessage } from "@/lib/apiError";
import { dollars } from "@/lib/money";
import { useCategories, useSettings } from "@/services/setupService";
import { useChangeIncome, useIncomeMonth } from "@/services/incomeService";
import type { IncomeInput, IncomeEntry } from "@/types/income";

type Dialog = { categoryId: number; entry?: IncomeEntry };
type Undo = { id: number; action: "restore" | "delete" };
export function IncomeScreen() {
  const { sessionId } = useAuth();
  return sessionId ? (
    <IncomeAccount key={sessionId} sessionId={sessionId} />
  ) : null;
}
function IncomeAccount({ sessionId }: { sessionId: string }) {
  const t = useT();
  const toast = useToast();
  const today = getAppDate(),
    thisMonth = today.slice(0, 7);
  const [month, setMonth] = useState(thisMonth);
  const [dialog, setDialog] = useState<Dialog | null>(null);
  const [undo, setUndo] = useState<Undo | null>(null);
  const salaryKey = useRef<string | null>(null);
  const monthQuery = useIncomeMonth(sessionId, month),
    settings = useSettings(sessionId),
    categories = useCategories(sessionId),
    change = useChangeIncome(sessionId);
  const busy = change.isPending;
  async function save(input: IncomeInput, requestId: string) {
    const entry = await change.mutateAsync(
      dialog?.entry
        ? { kind: "edit", id: dialog.entry.id, input }
        : { kind: "add", requestId, input },
    );
    if (entry) setMonth(entry.receivedOn.slice(0, 7));
    setUndo(null);
    setDialog(null);
    toast(t("income.saved"), "success");
  }
  async function remove() {
    if (!dialog?.entry) return;
    const id = dialog.entry.id;
    await change.mutateAsync({ kind: "delete", id });
    setUndo({ id, action: "restore" });
    setDialog(null);
  }
  async function salary() {
    if (busy) return;
    salaryKey.current ??= crypto.randomUUID();
    try {
      const entry = await change.mutateAsync({
        kind: "salary",
        requestId: salaryKey.current,
      });
      salaryKey.current = null;
      if (entry) {
        setMonth(entry.receivedOn.slice(0, 7));
        setUndo({ id: entry.id, action: "delete" });
      }
    } catch (e) {
      toast(getApiErrorMessage(e, t("common.error")), "error");
    }
  }
  async function undoLast() {
    if (!undo || busy) return;
    try {
      await change.mutateAsync({ kind: undo.action, id: undo.id });
      setUndo(null);
      toast(t("income.undone"), "success");
    } catch (e) {
      toast(getApiErrorMessage(e, t("common.error")), "error");
    }
  }
  if (monthQuery.isError || settings.isError || categories.isError)
    return (
      <EmptyState title={t("income.loadError")}>
        <Button
          onClick={() => {
            void monthQuery.refetch();
            void settings.refetch();
            void categories.refetch();
          }}
        >
          {t("common.retry")}
        </Button>
      </EmptyState>
    );
  const data = monthQuery.data,
    account = settings.data;
  if (!account || !data || !categories.data) return <PageSkeleton />;
  const incomeCategories = categories.data.filter((c) => c.kind === "INCOME");
  const visible = incomeCategories.filter((c) => !c.hidden);
  const salaryCategory = visible.find((c) => c.name === "Salary");
  const ready = account.manualKhrPerUsd != null && visible.length > 0;
  const payday =
    month === thisMonth &&
    account.paydayDays.includes(Number(today.slice(-2))) &&
    !data.entries.some(
      (e) => e.categoryId === salaryCategory?.id && e.receivedOn === today,
    );
  return (
    <div className="space-y-5">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-4xl font-semibold tracking-tight">
          {t("income.title")}
        </h1>
        <Button
          disabled={!ready || busy}
          onClick={() => setDialog({ categoryId: visible[0].id })}
        >
          <Plus size={17} />
          {t("income.add")}
        </Button>
      </header>
      <Card className="space-y-5 border-primary-200 bg-primary-50/60">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <p className="text-sm font-medium text-primary-700">
              {t("income.total")}
            </p>
            <p className="mt-1 break-all text-4xl font-bold tabular-nums text-primary-900">
              {dollars(data.totalUsdCents)}
            </p>
          </div>
          <MonthPicker
            month={month}
            thisMonth={thisMonth}
            setMonth={setMonth}
          />
        </div>
        {ready ? (
          <div className="space-y-3 border-t border-primary-200 pt-4">
            {payday && (
              <p className="text-sm font-semibold text-primary-800">
                {t("income.payday")}
              </p>
            )}
            <div className="flex flex-wrap gap-2">
              {salaryCategory && (
                <Button disabled={busy} onClick={salary}>
                  <Wallet size={16} />
                  {t("income.salary", {
                    amount: dollars(account.salaryPresetCents),
                  })}
                </Button>
              )}
              {visible
                .filter((c) => c.id !== salaryCategory?.id)
                .map((c) => (
                  <Button
                    key={c.id}
                    variant="outline"
                    disabled={busy}
                    onClick={() => setDialog({ categoryId: c.id })}
                  >
                    + {c.name}
                  </Button>
                ))}
            </div>
          </div>
        ) : (
          <p className="text-sm">
            {t("income.setup")}{" "}
            <Link
              className="font-semibold text-primary-700 underline"
              href="/dashboard"
            >
              {t("setup.title")}
            </Link>
          </p>
        )}
      </Card>
      {undo && (
        <div
          role="status"
          className="flex items-center justify-between rounded-xl border border-primary-200 bg-white px-4 py-1 text-sm"
        >
          {t(
            undo.action === "restore" ? "income.deleted" : "income.salaryAdded",
          )}
          <Button variant="ghost" disabled={busy} onClick={undoLast}>
            {t("income.undo")}
          </Button>
        </div>
      )}
      <IncomeEntries
        key={month}
        data={data}
        onEdit={(entry) => setDialog({ entry, categoryId: entry.categoryId })}
      />
      {dialog && (
        <IncomeDialog
          sessionId={sessionId}
          entry={dialog.entry}
          categoryId={dialog.categoryId}
          categories={incomeCategories}
          rate={dialog.entry?.khrPerUsd ?? account.manualKhrPerUsd!}
          pending={busy}
          onClose={() => setDialog(null)}
          onSave={save}
          onDelete={remove}
        />
      )}
    </div>
  );
}
