import { Card } from "@/components/ui/Card";
import { useT } from "@/i18n/useT";
import { dollars } from "@/lib/money";
import type { CategoryTotal } from "@/types/money";
export function CategoryBreakdown({
  rows,
  expense = false,
}: {
  rows: CategoryTotal[];
  expense?: boolean;
}) {
  const t = useT();
  if (!rows.length) return null;
  return (
    <Card>
      <h2 className="text-lg font-semibold">{t("income.categories")}</h2>
      <ul className="mt-4 space-y-4">
        {rows.map((c) => (
          <li key={c.categoryId}>
            <div className="flex flex-wrap justify-between gap-x-2 text-sm">
              <span className="font-medium">{c.name}</span>
              <span className="tabular-nums">
                {dollars(c.totalUsdCents)} · {c.percent}%
              </span>
            </div>
            <div
              aria-hidden
              className="mt-2 h-1.5 overflow-hidden rounded-full bg-primary-50"
            >
              <div
                className={
                  expense ? "h-full bg-rose-500" : "h-full bg-primary-600"
                }
                style={{ width: c.percent + "%" }}
              />
            </div>
          </li>
        ))}
      </ul>
    </Card>
  );
}
