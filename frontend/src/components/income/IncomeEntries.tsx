"use client";
import { useState } from "react";
import { ChevronRight } from "lucide-react";
import { Card } from "@/components/ui/Card";
import { useT } from "@/i18n/useT";
import { useLocale } from "@/hooks/useLocale";
import { dollars } from "@/lib/money";
import { CategoryBreakdown } from "@/components/ledger/CategoryBreakdown";
import { formatAppDate } from "@/lib/appTime";
import type { IncomeMonth, IncomeEntry } from "@/types/income";

export function IncomeEntries({
  data,
  onEdit,
}: {
  data: IncomeMonth;
  onEdit: (entry: IncomeEntry) => void;
}) {
  const t = useT();
  const { locale } = useLocale();
  const [category, setCategory] = useState("");
  const filter = data.byCategory.some(
    (row) => String(row.categoryId) === category,
  )
    ? category
    : "";
  const rows = data.entries.filter(
    (e) => !filter || String(e.categoryId) === filter,
  );
  const groups = new Map<string, IncomeEntry[]>();
  for (const row of rows) {
    const group = groups.get(row.receivedOn);
    if (group) group.push(row);
    else groups.set(row.receivedOn, [row]);
  }
  return (
    <div className="grid items-start gap-5 md:grid-cols-[minmax(0,1.65fr)_minmax(0,1fr)]">
      <Card className="min-w-0">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-semibold">{t("income.entries")}</h2>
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
        {!rows.length && (
          <p className="mt-5 text-sm leading-6 text-slate-600">
            {t(filter ? "income.emptyCategory" : "income.empty")}
          </p>
        )}
        {Array.from(groups, ([day, entries]) => (
          <section key={day} className="mt-6">
            <h3 className="mb-2 text-sm font-medium text-slate-600">
              <time dateTime={day}>{formatAppDate(day, locale)}</time>
            </h3>
            <ul className="divide-y divide-slate-100 border-t border-slate-200">
              {entries.map((e) => (
                <li key={e.id}>
                  <button
                    type="button"
                    onClick={() => onEdit(e)}
                    className="flex w-full items-center gap-2 rounded px-1 py-3 text-left hover:bg-primary-50"
                  >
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
                    <span className="min-w-0 break-all text-right font-semibold tabular-nums text-primary-700">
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
              ))}
            </ul>
          </section>
        ))}
      </Card>
      <CategoryBreakdown rows={data.byCategory} />
    </div>
  );
}
