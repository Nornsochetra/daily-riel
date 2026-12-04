import { useT } from "@/i18n/useT";
import { useLocale } from "@/hooks/useLocale";
import { formatAppDate } from "@/lib/appTime";
import { dollars } from "@/lib/money";
import { Card } from "@/components/ui/Card";
import type { BudgetDay } from "@/types/dashboard";

export function BudgetChart({ days }: { days: BudgetDay[] }) {
  const t = useT();
  const { locale } = useLocale();
  const peak = days.reduce(
    (max, d) =>
      [BigInt(d.limitCents), BigInt(d.spentCents)].reduce(
        (a, b) => (a > b ? a : b),
        max,
      ),
    1n,
  );
  function height(cents: string) {
    return (
      (BigInt(cents) === 0n
        ? 0
        : Math.max(2, Number((BigInt(cents) * 100n) / peak))) + "%"
    );
  }
  return (
    <Card className="min-w-0">
      <h2 className="text-lg font-semibold">{t("budget.chart")}</h2>
      <div className="mt-2 flex gap-4 text-sm text-slate-600">
        <span>
          <i className="mr-1 inline-block size-2 rounded-sm bg-teal-600" />
          {t("budget.limit")}
        </span>
        <span>
          <i className="mr-1 inline-block size-2 rounded-sm bg-amber-500" />
          {t("budget.spent")}
        </span>
      </div>
      <div aria-hidden="true" className="mt-5 overflow-x-auto">
        <div className="flex gap-1" style={{ minWidth: days.length * 25 }}>
          {days.map((d) => (
            <div
              key={d.date}
              className="min-w-0 flex-1 text-center"
              title={
                formatAppDate(d.date, locale) +
                " · " +
                t("budget.limit") +
                " " +
                dollars(d.limitCents) +
                " · " +
                t("budget.spent") +
                " " +
                dollars(d.spentCents)
              }
            >
              <div className="flex h-24 items-end justify-center gap-px border-b border-slate-300">
                <span
                  className="w-2 rounded-t-sm bg-teal-600"
                  style={{ height: height(d.limitCents) }}
                />
                <span
                  className="w-2 rounded-t-sm bg-amber-500"
                  style={{ height: height(d.spentCents) }}
                />
              </div>
              <span className="text-sm text-slate-600">
                {Number(d.date.slice(-2))}
              </span>
            </div>
          ))}
        </div>
      </div>
      <details className="mt-4 text-sm">
        <summary className="cursor-pointer font-medium text-primary-700">
          {t("budget.details")}
        </summary>
        <table className="mt-2 w-full text-left tabular-nums">
          <thead>
            <tr>
              <th>{t("budget.day")}</th>
              <th>{t("budget.limit")}</th>
              <th>{t("budget.spent")}</th>
            </tr>
          </thead>
          <tbody>
            {days.map((d) => (
              <tr key={d.date}>
                <td>{d.date}</td>
                <td>{dollars(d.limitCents)}</td>
                <td>{dollars(d.spentCents)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </details>
    </Card>
  );
}
