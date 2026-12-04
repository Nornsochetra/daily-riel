"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { Plus, Settings2 } from "lucide-react";
import { useT } from "@/i18n/useT";
import { useAuth } from "@/hooks/useAuth";
import { MonthPicker } from "@/components/ledger/MonthPicker";
import { useToast } from "@/hooks/useToast";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { PageSkeleton } from "@/components/layout/PageSkeleton";
import { ExpenseDialog } from "@/components/expense/ExpenseDialog";
import { ExpenseEntries } from "@/components/expense/ExpenseEntries";
import { useAppToday } from "@/hooks/useAppToday";
import { useDashboard } from "@/services/dashboardService";
import { getApiErrorMessage } from "@/lib/apiError";
import { dollars } from "@/lib/money";
import { useCategories, useSettings } from "@/services/setupService";
import { useChangeExpense, useExpenseMonth } from "@/services/expenseService";
import { useFavourites } from "@/services/favouriteService";
import { FavouriteManager } from "@/components/expense/FavouriteManager";
import { formatFavouriteAmount } from "@/lib/money";
import type { ExpenseInput, ExpenseEntry } from "@/types/expense";

type Dialog = { categoryId: number; entry?: ExpenseEntry };
type Undo = { id: number; action: "restore" | "delete" };
export function ExpenseScreen({ openAdd = false }: { openAdd?: boolean }) {
  const { sessionId } = useAuth();
  return sessionId ? (
    <ExpenseAccount key={sessionId} sessionId={sessionId} openAdd={openAdd} />
  ) : null;
}
function ExpenseAccount({
  sessionId,
  openAdd,
}: {
  sessionId: string;
  openAdd: boolean;
}) {
  const t = useT();
  const toast = useToast();
  const budget = useDashboard(sessionId);
  const today = useAppToday(),
    thisMonth = today.slice(0, 7);
  const [month, setMonth] = useState(thisMonth);
  const [dialog, setDialog] = useState<Dialog | null>(
    openAdd ? { categoryId: 0 } : null,
  );
  const [undo, setUndo] = useState<Undo | null>(null);
  const tapKeys = useRef(new Map<number, string>());
  const [managing, setManaging] = useState(false);
  const favourites = useFavourites(sessionId);
  const monthQuery = useExpenseMonth(sessionId, month),
    settings = useSettings(sessionId),
    categories = useCategories(sessionId),
    change = useChangeExpense(sessionId);
  const busy = change.isPending;
  async function save(input: ExpenseInput, requestId: string) {
    const entry = await change.mutateAsync(
      dialog?.entry
        ? { kind: "edit", id: dialog.entry.id, input }
        : { kind: "add", requestId, input },
    );
    if (entry) setMonth(entry.spentOn.slice(0, 7));
    setUndo(null);
    setDialog(null);
    toast(t("expense.saved"), "success");
  }
  async function remove() {
    if (!dialog?.entry) return;
    const id = dialog.entry.id;
    await change.mutateAsync({ kind: "delete", id });
    setUndo({ id, action: "restore" });
    setDialog(null);
  }
  async function recordFavourite(id: number) {
    if (busy) return;
    const requestId = tapKeys.current.get(id) ?? crypto.randomUUID();
    tapKeys.current.set(id, requestId);
    try {
      const entry = await change.mutateAsync({
        kind: "favourite",
        id,
        requestId,
      });
      tapKeys.current.delete(id);
      if (entry) {
        setMonth(entry.spentOn.slice(0, 7));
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
  if (
    monthQuery.isError ||
    favourites.isError ||
    settings.isError ||
    categories.isError
  )
    return (
      <EmptyState title={t("expense.loadError")}>
        <Button
          onClick={() => {
            void monthQuery.refetch();
            void settings.refetch();
            void categories.refetch();
            void favourites.refetch();
          }}
        >
          {t("common.retry")}
        </Button>
      </EmptyState>
    );
  const data = monthQuery.data,
    account = settings.data;
  if (!account || !data || !categories.data || !favourites.data)
    return <PageSkeleton />;
  const expenseCategories = categories.data.filter((c) => c.kind === "EXPENSE");
  const visible = expenseCategories.filter((c) => !c.hidden);
  const ready = account.manualKhrPerUsd != null && visible.length > 0;
  return (
    <div className="space-y-5">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-4xl font-semibold tracking-tight">
          {t("expense.title")}
        </h1>
        <Button
          disabled={!ready || busy}
          onClick={() => setDialog({ categoryId: visible[0].id })}
        >
          <Plus size={17} />
          {t("expense.add")}
        </Button>
      </header>
      <Card className="space-y-5 border-rose-200 bg-rose-50/50">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <p className="text-sm font-medium text-primary-700">
              {t("expense.total")}
            </p>
            <p className="mt-1 break-all text-4xl font-bold tabular-nums text-rose-900">
              {dollars(data.totalUsdCents)}
            </p>
          </div>
          <MonthPicker
            month={month}
            thisMonth={thisMonth}
            setMonth={setMonth}
          />
        </div>
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-rose-200 pt-4">
          <p className="font-semibold">
            {t("expense.today")}{" "}
            <span className="ml-1 tabular-nums text-rose-800">
              {dollars(
                budget.data?.period.spentTodayCents ?? data.todayUsdCents,
              )}
            </span>
            {budget.data && (
              <span className="ml-3">
                {t("budget.left")} {dollars(budget.data.period.leftTodayCents)}
              </span>
            )}
          </p>
          <Button
            variant="outline"
            disabled={busy}
            onClick={() => setManaging(true)}
          >
            <Settings2 size={16} />
            {t("expense.manage")}
          </Button>
        </div>
        {ready ? (
          <div className="flex flex-wrap gap-2">
            {favourites.data.map((f) => (
              <Button
                key={f.id}
                variant="outline"
                disabled={busy}
                onClick={() => recordFavourite(f.id)}
              >
                {f.name} {formatFavouriteAmount(f)}
              </Button>
            ))}
            {!favourites.data.length && (
              <p className="text-sm text-slate-600">
                {t("expense.noFavourites")}
              </p>
            )}
          </div>
        ) : (
          <p className="text-sm">
            {t("expense.setup")}{" "}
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
            undo.action === "restore" ? "expense.deleted" : "expense.recorded",
          )}
          <Button variant="ghost" disabled={busy} onClick={undoLast}>
            {t("income.undo")}
          </Button>
        </div>
      )}
      <ExpenseEntries
        key={month}
        data={data}
        categories={expenseCategories}
        onEdit={(entry) => setDialog({ entry, categoryId: entry.categoryId })}
      />
      {managing && (
        <FavouriteManager
          sessionId={sessionId}
          items={favourites.data}
          categories={visible}
          rate={account.manualKhrPerUsd}
          onClose={() => setManaging(false)}
        />
      )}
      {dialog && (dialog.entry || ready) && (
        <ExpenseDialog
          sessionId={sessionId}
          entry={dialog.entry}
          favourites={favourites.data}
          categoryId={dialog.categoryId || visible[0].id}
          categories={expenseCategories}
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
