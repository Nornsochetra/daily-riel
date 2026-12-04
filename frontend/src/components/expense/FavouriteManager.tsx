"use client";
import { useState, type FormEvent } from "react";
import { ArrowUp, ArrowDown, Pencil, Trash2, Plus } from "lucide-react";
import { Modal } from "@/components/ui/Modal";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { AmountField } from "@/components/ledger/AmountField";
import { useT } from "@/i18n/useT";
import { useChangeFavourite } from "@/services/favouriteService";
import { validAmount, formatFavouriteAmount } from "@/lib/money";
import { getApiErrorMessage } from "@/lib/apiError";
import type { Category } from "@/types/setup";
import type { Favourite, FavouriteInput } from "@/types/expense";

interface Props {
  items: Favourite[];
  categories: Category[];
  rate: number | null;
  sessionId: string;
  onClose: () => void;
}
export function FavouriteManager({
  items,
  categories,
  rate,
  sessionId,
  onClose,
}: Props) {
  const t = useT();
  const change = useChangeFavourite(sessionId);
  const [draft, setDraft] = useState<(FavouriteInput & { id?: number }) | null>(
    null,
  );
  const [error, setError] = useState("");
  async function mutate(action: Parameters<typeof change.mutateAsync>[0]) {
    setError("");
    try {
      await change.mutateAsync(action);
      setDraft(null);
    } catch (e) {
      setError(getApiErrorMessage(e, t("common.error")));
    }
  }
  function move(index: number, delta: number) {
    const ids = items.map((f) => f.id);
    const next = index + delta;
    [ids[index], ids[next]] = [ids[next], ids[index]];
    void mutate({ kind: "order", ids });
  }
  const valid =
    draft &&
    draft.name.trim() &&
    validAmount(draft.amount, draft.currency) &&
    categories.some((c) => c.id === draft.categoryId);
  function save(event: FormEvent) {
    event.preventDefault();
    if (!draft || !valid || change.isPending) return;
    const { id, ...input } = draft;
    void mutate(id ? { kind: "edit", id, input } : { kind: "add", input });
  }
  function cancel() {
    setDraft(null);
    setError("");
  }
  return (
    <Modal
      title={t(
        draft
          ? draft.id
            ? "expense.editFavourite"
            : "expense.newFavourite"
          : "expense.manage",
      )}
      closeLabel={t("common.close")}
      onClose={() => {
        if (!change.isPending) onClose();
      }}
    >
      {draft ? (
        <form onSubmit={save}>
          <fieldset disabled={change.isPending} className="space-y-4">
            <div>
              <label htmlFor="fav-name" className="field-label">
                {t("expense.name")}
              </label>
              <Input
                id="fav-name"
                autoFocus
                value={draft.name}
                maxLength={100}
                required
                onChange={(e) => setDraft({ ...draft, name: e.target.value })}
              />
            </div>
            <AmountField
              id="fav-amount"
              amount={draft.amount}
              currency={draft.currency}
              rate={rate}
              onAmount={(amount) => setDraft({ ...draft, amount })}
              onCurrency={(currency) => setDraft({ ...draft, currency })}
            />
            <div>
              <label htmlFor="fav-category" className="field-label">
                {t("income.category")}
              </label>
              <select
                id="fav-category"
                className="h-12 w-full rounded-lg border border-slate-300 bg-white px-3"
                value={draft.categoryId}
                onChange={(e) =>
                  setDraft({ ...draft, categoryId: Number(e.target.value) })
                }
              >
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="flex flex-wrap justify-end gap-2">
              <Button variant="ghost" onClick={cancel}>
                {t("setup.cancel")}
              </Button>
              <Button
                type="submit"
                disabled={!valid}
                loading={change.isPending}
              >
                {t("expense.saveFavourite")}
              </Button>
            </div>
          </fieldset>
        </form>
      ) : (
        <>
          <ul className="divide-y divide-slate-200">
            {items.map((f, i) => (
              <li
                key={f.id}
                className="flex flex-wrap items-center justify-between gap-1 py-2"
              >
                <div className="min-w-0">
                  <p className="break-words font-semibold">{f.name}</p>
                  <span className="text-sm text-slate-600">
                    {formatFavouriteAmount(f)}
                  </span>
                </div>
                <div className="flex">
                  <Button
                    className="px-2"
                    variant="ghost"
                    aria-label={t("expense.up", { name: f.name })}
                    disabled={!i || change.isPending}
                    onClick={() => move(i, -1)}
                  >
                    <ArrowUp size={16} />
                  </Button>
                  <Button
                    className="px-2"
                    variant="ghost"
                    aria-label={t("expense.down", { name: f.name })}
                    disabled={i === items.length - 1 || change.isPending}
                    onClick={() => move(i, 1)}
                  >
                    <ArrowDown size={16} />
                  </Button>
                  <Button
                    className="px-2"
                    variant="ghost"
                    aria-label={t("expense.editNamed", { name: f.name })}
                    disabled={change.isPending}
                    onClick={() => {
                      setError("");
                      setDraft({
                        id: f.id,
                        name: f.name,
                        amount: f.amount,
                        categoryId: f.categoryId,
                        currency: f.currency,
                      });
                    }}
                  >
                    <Pencil size={16} />
                  </Button>
                  <Button
                    className="px-2 text-rose-700"
                    variant="ghost"
                    aria-label={t("expense.removeNamed", { name: f.name })}
                    disabled={change.isPending}
                    onClick={() => void mutate({ kind: "delete", id: f.id })}
                  >
                    <Trash2 size={16} />
                  </Button>
                </div>
              </li>
            ))}
          </ul>
          {!items.length && (
            <p className="text-sm text-slate-600">
              {t("expense.noFavourites")}
            </p>
          )}
          <Button
            className="mt-4"
            disabled={change.isPending || !categories.length}
            onClick={() => {
              setError("");
              setDraft({
                name: "",
                currency: "KHR",
                amount: "",
                categoryId: categories[0].id,
              });
            }}
          >
            <Plus size={16} />
            {t("expense.newFavourite")}
          </Button>
        </>
      )}
      {error && (
        <p role="alert" className="field-error">
          {error}
        </p>
      )}
    </Modal>
  );
}
