"use client";
import { useState } from "react";
import Link from "next/link";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { PageSkeleton } from "@/components/layout/PageSkeleton";
import { EmptyState } from "@/components/ui/EmptyState";
import { useT } from "@/i18n/useT";
import type { MessageKey } from "@/i18n/messages";
import { useLocale } from "@/hooks/useLocale";
import { useDashboard } from "@/services/dashboardService";
import { formatAppMonth } from "@/lib/appTime";
import { dollars } from "@/lib/money";
import { BudgetActions } from "./BudgetActions";
import { BudgetChart } from "./BudgetChart";
import { StartingMoneyDialog } from "./StartingMoneyDialog";

export function BudgetOverview({ sessionId }: { sessionId: string }) {
  const t = useT(),
    { locale } = useLocale(),
    budget = useDashboard(sessionId);
  const [opening, setOpening] = useState(false);
  if (!budget.data)
    return budget.isError ? (
      <EmptyState title={t("budget.loadError")}>
        <Button onClick={() => budget.refetch()}>{t("common.retry")}</Button>
      </EmptyState>
    ) : (
      <PageSkeleton />
    );
  const { date, period: p, month, days, paydayReminder } = budget.data;
  const fmt = new Intl.DateTimeFormat(locale === "km" ? "km-KH" : "en-GB", {
    day: "numeric",
    month: "short",
    timeZone: "UTC",
  });
  const shortDate = (iso: string) => fmt.format(new Date(iso + "T12:00:00Z"));
  const over = BigInt(p.leftTodayCents) < 0n;
  const rows: [MessageKey, string][] = [
    ["income.title", p.incomeCents],
    ["budget.spent", p.expenseCents],
    ["budget.saved", p.savedCents],
  ];
  if (p.startingCents !== "0") rows.push(["budget.opening", p.startingCents]);
  if (p.returnedCents !== "0") rows.push(["budget.returned", p.returnedCents]);
  if (p.netLoanCents !== "0") rows.push(["budget.loans", p.netLoanCents]);
  return (
    <div className="mb-6 grid min-w-0 gap-4 lg:grid-cols-2">
      <Card className="min-w-0 border-teal-200 bg-teal-50">
        <h2 className="font-semibold text-teal-900">{t("budget.left")}</h2>
        <p
          className={
            "mt-2 break-all text-5xl font-bold tabular-nums tracking-tight " +
            (over ? "text-rose-800" : "text-teal-950")
          }
        >
          {dollars(p.leftTodayCents)}
        </p>
        {p.approxKhr !== null && (
          <p className="mt-1 text-teal-800">
            ≈ {BigInt(p.approxKhr).toLocaleString()} ៛
          </p>
        )}
        <dl className="mt-5 flex flex-wrap gap-x-8 gap-y-2">
          {[
            [t("budget.limit"), p.limitCents],
            [t("expense.today"), p.spentTodayCents],
          ].map(([label, value]) => (
            <div key={label}>
              <dt className="text-sm text-slate-600">{label}</dt>
              <dd className="font-semibold tabular-nums">{dollars(value)}</dd>
            </div>
          ))}
        </dl>
        {p.overBudgetCents !== "0" ? (
          <p className="mt-3 text-sm font-medium text-rose-800">
            {t("budget.over", { amount: dollars(p.overBudgetCents) })}
          </p>
        ) : over ? (
          <p className="mt-3 text-sm text-rose-800">
            {t("budget.dailyOver", {
              amount: dollars(-BigInt(p.leftTodayCents)),
            })}
          </p>
        ) : p.nearLimit ? (
          <p className="mt-3 text-sm text-amber-800">{t("budget.low")}</p>
        ) : p.needsIncome ? (
          <Link
            className="mt-3 block text-sm font-medium text-teal-800 underline"
            href="/income"
          >
            {t("budget.empty")}
          </Link>
        ) : null}
        <BudgetActions
          key={date}
          sessionId={sessionId}
          payday={paydayReminder}
        />
      </Card>
      <Card className="min-w-0">
        <p className="text-sm text-slate-600">{t("income.current")}</p>
        <h2 className="mt-1 text-xl font-semibold">
          {formatAppMonth(date.slice(0, 7), locale)}
        </h2>
        <dl className="mt-6 grid grid-cols-3 gap-2 border-t border-slate-200 pt-5">
          {(
            [
              [
                t("income.title"),
                month.incomeCents,
                "/income",
                "text-teal-800",
              ],
              [
                t("expense.title"),
                month.expenseCents,
                "/expenses",
                "text-rose-800",
              ],
              [t("budget.balance"), month.balanceCents, null, "text-slate-900"],
            ] as const
          ).map(([label, value, href, color]) => (
            <div key={label} className="min-w-0">
              <dt className="text-sm text-slate-600">
                {href ? (
                  <Link className="underline underline-offset-4" href={href}>
                    {label}
                  </Link>
                ) : (
                  label
                )}
              </dt>
              <dd
                className={
                  "mt-1 break-all text-base font-semibold tabular-nums sm:text-2xl " +
                  color
                }
              >
                {dollars(value)}
              </dd>
            </div>
          ))}
        </dl>
      </Card>
      <Card>
        <h2 className="text-lg font-semibold">{t("budget.period")}</h2>
        <p className="mt-1 text-slate-700">
          {shortDate(p.start)} – {shortDate(p.end)}
        </p>
        <p className="mt-1 text-sm text-slate-600">
          {t("budget.next", {
            date: shortDate(p.nextPayday),
            days: p.daysLeft,
          })}
        </p>
        <dl className="my-4 space-y-2 border-y border-slate-200 py-4">
          {[
            ...rows,
            ["budget.remaining", p.remainingCents] as [MessageKey, string],
          ].map(([key, value]) => (
            <div
              key={key}
              className={
                "flex justify-between gap-2 " +
                (key === "budget.remaining" ? "font-semibold" : "text-sm")
              }
            >
              <dt>{t(key)}</dt>
              <dd className="tabular-nums">{dollars(value)}</dd>
            </div>
          ))}
        </dl>
        <Button variant="outline" onClick={() => setOpening(true)}>
          {t("budget.editOpening")}
        </Button>
      </Card>
      <BudgetChart days={days} />
      {opening && (
        <StartingMoneyDialog
          key={date}
          sessionId={sessionId}
          date={date}
          cents={p.manualOpeningTodayCents}
          close={() => setOpening(false)}
        />
      )}
    </div>
  );
}
