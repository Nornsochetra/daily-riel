"use client";
import { useState } from "react";
import {
  ChevronRight,
  Coffee,
  Fuel,
  Smartphone,
  Utensils,
  ShoppingBag,
  HeartPulse,
  Users,
  Gamepad2,
  CircleEllipsis,
} from "lucide-react";
import { Card } from "@/components/ui/Card";
import { useT } from "@/i18n/useT";
import { useLocale } from "@/hooks/useLocale";
import { dollars } from "@/lib/money";
import { CategoryBreakdown } from "@/components/ledger/CategoryBreakdown";
import { formatAppDate } from "@/lib/appTime";
import type { ExpenseMonth, ExpenseEntry } from "@/types/expense";

import type { Category } from "@/types/setup";
const icons = {
  coffee: Coffee,
  fuel: Fuel,
  smartphone: Smartphone,
  utensils: Utensils,
  "shopping-bag": ShoppingBag,
  "heart-pulse": HeartPulse,
  users: Users,
  "gamepad-2": Gamepad2,
};
export function ExpenseEntries({
  data,
  onEdit,
  categories,
}: {
  data: ExpenseMonth;
  categories: Category[];
  onEdit: (entry: ExpenseEntry) => void;
}) {
  const t = useT();
  const { locale } = useLocale();
  const [category, setCategory] = useState("");
  const [search, setSearch] = useState("");
  const query = search.trim().toLocaleLowerCase();
  const filter = data.byCategory.some(
    (row) => String(row.categoryId) === category,
  )
    ? category
    : "";
  const rows = data.entries.filter(
    (e) =>
      (!filter || String(e.categoryId) === filter) &&
      e.note.toLocaleLowerCase().includes(query),
  );
  const dayTotals = new Map<string, bigint>();
  for (const e of data.entries)
    dayTotals.set(
      e.spentOn,
      (dayTotals.get(e.spentOn) ?? 0n) + BigInt(e.amountUsdCents),
    );
  const groups = new Map<string, ExpenseEntry[]>();
  for (const row of rows) {
    const group = groups.get(row.spentOn);
    if (group) group.push(row);
    else groups.set(row.spentOn, [row]);
  }
  return (
    <div className="grid items-start gap-5 md:grid-cols-[minmax(0,1.65fr)_minmax(0,1fr)]">
      <Card className="min-w-0">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-semibold">{t("expense.entries")}</h2>
          {data.entries.length > 0 && (
            <select
              aria-label={t("income.category")}
              className="max-w-full rounded-md border border-slate-300 bg-white px-2 py-2 text-sm"
              value={filter}
              onChange={(e) => setCategory(e.target.value)}
            >
              <option value="">{t("income.all")}</option>
              {data.byCategory.map((c) => (
                <option key={c.categoryId} value={c.categoryId}>
                  {c.name}
                </option>
              ))}
            </select>
          )}
        </header>
        {!!data.entries.length && (
          <input
            type="search"
            aria-label={t("expense.search")}
            placeholder={t("expense.search")}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="mt-3 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
        )}
        {!rows.length && (
          <p className="mt-5 text-sm leading-6 text-slate-600">
            {t(filter || query ? "expense.noMatches" : "expense.empty")}
          </p>
        )}
        {Array.from(groups, ([day, entries]) => (
          <section key={day} className="mt-6">
            <h3 className="mb-2 flex flex-wrap justify-between gap-2 text-sm font-medium text-slate-600">
              <time dateTime={day}>{formatAppDate(day, locale)}</time>
              <span className="tabular-nums">
                {dollars(dayTotals.get(day)!)}
              </span>
            </h3>
            <ul className="divide-y divide-slate-100 border-t border-slate-200">
              {entries.map((e) => {
                const key = categories.find((c) => c.id === e.categoryId)?.icon;
                const Icon = icons[key as keyof typeof icons] ?? CircleEllipsis;
                return (
                  <li key={e.id}>
                    <button
                      type="button"
                      onClick={() => onEdit(e)}
                      className="flex w-full items-center gap-2 rounded px-1 py-3 text-left hover:bg-primary-50"
                    >
                      <Icon
                        size={18}
                        aria-hidden
                        className="shrink-0 text-rose-600"
                      />
                      <span className="min-w-0 flex-1">
                        <span className="block break-words font-semibold">
                          {e.note || e.categoryName}
                        </span>
                        {e.note && (
                          <span className="text-sm text-slate-600">
                            {e.categoryName}
                          </span>
                        )}
                      </span>
                      <span className="min-w-0 break-all text-right font-semibold tabular-nums text-rose-700">
                        −
                        {e.currency === "USD"
                          ? dollars(e.amountUsdCents)
                          : BigInt(e.amount).toLocaleString("en-US") + " ៛"}
                        {e.currency === "KHR" && (
                          <small className="block text-slate-600">
                            ≈ {dollars(e.amountUsdCents)}
                          </small>
                        )}
                      </span>
                      <ChevronRight
                        className="shrink-0 text-slate-400"
                        size={16}
                        aria-hidden
                      />
                    </button>
                  </li>
                );
              })}
            </ul>
          </section>
        ))}
      </Card>
      <CategoryBreakdown expense rows={data.byCategory} />
    </div>
  );
}
