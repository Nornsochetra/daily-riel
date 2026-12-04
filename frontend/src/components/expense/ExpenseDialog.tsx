"use client";
import { useState, type FormEvent } from "react";
import { Trash2 } from "lucide-react";
import { Modal } from "@/components/ui/Modal";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { useT } from "@/i18n/useT";
import { getAppDate } from "@/lib/appTime";
import { validAmount } from "@/lib/money";
import { AmountField } from "@/components/ledger/AmountField";
import { BudgetPreviewLine } from "@/components/ledger/BudgetPreviewLine";
import { getApiErrorMessage } from "@/lib/apiError";
import type { ExpenseEntry, ExpenseInput, Favourite } from "@/types/expense";
import type { Category } from "@/types/setup";

interface Props {
  sessionId: string;
  entry?: ExpenseEntry;
  favourites: Favourite[];
  categoryId: number;
  categories: Category[];
  rate: number;
  pending: boolean;
  onClose: () => void;
  onSave: (input: ExpenseInput, requestId: string) => Promise<void>;
  onDelete: () => Promise<void>;
}
export function ExpenseDialog({
  sessionId,
  entry,
  favourites,
  categoryId,
  categories,
  rate,
  pending,
  onClose,
  onSave,
  onDelete,
}: Props) {
  const t = useT();
  const today = getAppDate();
  const [input, setInput] = useState<ExpenseInput>(() => ({
    amount: entry?.amount ?? "",
    currency: entry?.currency ?? "KHR",
    spentOn: entry?.spentOn ?? today,
    categoryId: entry?.categoryId ?? categoryId,
    note: entry?.note ?? "",
    favouriteId: entry?.favouriteId ?? null,
  }));
  const [requestId] = useState(() => crypto.randomUUID());
  const [error, setError] = useState("");
  const valid = validAmount(input.amount, input.currency);
  const dateValid = !!input.spentOn && input.spentOn <= today;
  const dirty =
    !entry ||
    input.favouriteId !== entry.favouriteId ||
    Number(input.categoryId) !== entry.categoryId ||
    input.spentOn !== entry.spentOn ||
    input.note.trim() !== entry.note ||
    input.currency !== entry.currency ||
    input.amount !== entry.amount;
  function update<K extends keyof ExpenseInput>(
    key: K,
    value: ExpenseInput[K],
  ) {
    setInput({ ...input, [key]: value });
    setError("");
  }
  async function submit(e: FormEvent) {
    e.preventDefault();
    if (!valid || !dateValid || pending || !dirty) return;
    try {
      await onSave(input, requestId);
    } catch (e) {
      setError(getApiErrorMessage(e, t("common.error")));
    }
  }
  async function remove() {
    try {
      await onDelete();
    } catch (e) {
      setError(getApiErrorMessage(e, t("common.error")));
    }
  }
  return (
    <Modal
      title={t(entry ? "expense.edit" : "expense.add")}
      closeLabel={t("common.close")}
      onClose={() => {
        if (!pending) onClose();
      }}
    >
      <form onSubmit={submit}>
        <fieldset disabled={pending} className="space-y-5">
          {favourites.length > 0 && (
            <div>
              <p className="field-label">{t("expense.favourites")}</p>
              <div className="flex flex-wrap gap-2">
                {favourites.map((f) => (
                  <Button
                    key={f.id}
                    variant="outline"
                    onClick={() => {
                      setInput({
                        ...input,
                        amount: f.amount,
                        currency: f.currency,
                        categoryId: f.categoryId,
                        note: f.name,
                        favouriteId: f.id,
                      });
                      setError("");
                    }}
                  >
                    {f.name}
                  </Button>
                ))}
              </div>
            </div>
          )}
          <AmountField
            id="expense-amount"
            autoFocus
            amount={input.amount}
            currency={input.currency}
            rate={rate}
            onAmount={(v) => update("amount", v)}
            onCurrency={(c) => update("currency", c)}
          />
          <div>
            <label htmlFor="expense-category" className="field-label">
              {t("income.category")}
            </label>
            <select
              id="expense-category"
              className="h-12 w-full rounded-lg border border-slate-300 bg-white px-3"
              value={input.categoryId}
              onChange={(e) => update("categoryId", Number(e.target.value))}
            >
              {categories
                .filter((c) => !c.hidden || c.id === entry?.categoryId)
                .map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
            </select>
          </div>
          <div>
            <label htmlFor="expense-note" className="field-label">
              {t("income.note")}
            </label>
            <Input
              id="expense-note"
              maxLength={500}
              value={input.note}
              onChange={(e) => update("note", e.target.value)}
            />
          </div>
          <div>
            <label htmlFor="expense-date" className="field-label">
              {t("expense.date")}
            </label>
            <Input
              type="date"
              id="expense-date"
              min="0001-01-01"
              max={today}
              required
              value={input.spentOn}
              onChange={(e) => update("spentOn", e.target.value)}
            />
            {!dateValid && (
              <p className="field-error">{t("income.invalidDate")}</p>
            )}
          </div>
        </fieldset>
        {valid &&
          dateValid &&
          (!entry ||
            input.spentOn !== entry.spentOn ||
            input.currency !== entry.currency ||
            input.categoryId !== entry.categoryId ||
            input.amount !== entry.amount) && (
            <BudgetPreviewLine
              sessionId={sessionId}
              draft={{
                kind: "EXPENSE",
                id: entry?.id,
                date: input.spentOn,
                amount: input.amount,
                currency: input.currency,
              }}
            />
          )}
        {error && (
          <p role="alert" className="field-error">
            {error}
          </p>
        )}
        <footer className="mt-5 flex justify-between gap-2 border-t border-slate-200 pt-4">
          {entry && (
            <Button
              variant="ghost"
              className="px-2 text-red-700 hover:bg-red-50"
              disabled={pending}
              onClick={remove}
            >
              <Trash2 size={16} />
              {t("income.remove")}
            </Button>
          )}
          <Button
            type="submit"
            className="ml-auto"
            disabled={!valid || !dateValid || !dirty}
            loading={pending}
          >
            {t(entry ? "income.changes" : "expense.save")}
          </Button>
        </footer>
      </form>
    </Modal>
  );
}
