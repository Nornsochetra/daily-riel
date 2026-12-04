import { useState, useRef } from "react";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { useT } from "@/i18n/useT";
import { useChangeIncome } from "@/services/incomeService";
import { useChangeExpense } from "@/services/expenseService";
import { useFavourites } from "@/services/favouriteService";
import { useSettings, useCategories } from "@/services/setupService";
import { dollars, formatFavouriteAmount } from "@/lib/money";
import { getApiErrorMessage } from "@/lib/apiError";

export function BudgetActions({
  sessionId,
  payday,
}: {
  sessionId: string;
  payday: boolean;
}) {
  const t = useT(),
    income = useChangeIncome(sessionId),
    expense = useChangeExpense(sessionId);
  const settings = useSettings(sessionId),
    categories = useCategories(sessionId),
    favourites = useFavourites(sessionId);
  const [undo, setUndo] = useState<{ income: boolean; id: number } | null>(
    null,
  );
  const [error, setError] = useState("");
  const requests = useRef(new Map<number | "salary", string>());
  const busy = income.isPending || expense.isPending;
  async function record(key: number | "salary") {
    const requestId = requests.current.get(key) ?? crypto.randomUUID();
    requests.current.set(key, requestId);
    setError("");
    try {
      const entry =
        key === "salary"
          ? await income.mutateAsync({ kind: "salary", requestId })
          : await expense.mutateAsync({
              kind: "favourite",
              id: key,
              requestId,
            });
      requests.current.delete(key);
      if (entry) setUndo({ income: key === "salary", id: entry.id });
    } catch (e) {
      setError(getApiErrorMessage(e, t("common.error")));
    }
  }
  async function revert() {
    if (!undo) return;
    try {
      await (undo.income ? income : expense).mutateAsync({
        kind: "delete",
        id: undo.id,
      });
      setUndo(null);
      setError("");
    } catch (e) {
      setError(getApiErrorMessage(e, t("common.error")));
    }
  }
  return (
    <div className="mt-4 border-t border-teal-200 pt-4 text-sm">
      {payday && (
        <div className="mb-2 flex flex-wrap items-center gap-2 font-semibold">
          {t("income.payday")}
          {settings.data?.manualKhrPerUsd &&
            categories.data?.some(
              (c) => c.kind === "INCOME" && !c.hidden && c.name === "Salary",
            ) && (
              <Button disabled={busy} onClick={() => record("salary")}>
                {t("income.salary", {
                  amount: dollars(settings.data.salaryPresetCents),
                })}
              </Button>
            )}
        </div>
      )}
      <div className="flex flex-wrap items-center gap-2">
        {settings.data?.manualKhrPerUsd &&
          favourites.data?.map((f) => (
            <Button
              key={f.id}
              variant="outline"
              disabled={busy}
              onClick={() => record(f.id)}
            >
              {f.name} {formatFavouriteAmount(f)}
            </Button>
          ))}
        <Link
          href="/expenses?add=1"
          className="rounded-lg px-2 py-2 font-semibold text-teal-800 underline"
        >
          + {t("expense.add")}
        </Link>
      </div>
      {undo && (
        <div role="status" className="mt-2 flex items-center gap-2">
          {t(undo.income ? "income.salaryAdded" : "expense.recorded")}{" "}
          <Button variant="ghost" disabled={busy} onClick={revert}>
            {t("income.undo")}
          </Button>
        </div>
      )}
      {error && (
        <p role="alert" className="field-error">
          {error}
        </p>
      )}
    </div>
  );
}
