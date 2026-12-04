"use client";
import { useState } from "react";
import { Pencil } from "lucide-react";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { PageSkeleton } from "@/components/layout/PageSkeleton";
import { useCategories, useSettings } from "@/services/setupService";
import { useT } from "@/i18n/useT";
import { SettingsForm, salaryDollars } from "@/components/setup/SettingsForm";

export function AccountSetup({ sessionId }: { sessionId: string }) {
  const t = useT();
  const [editing, setEditing] = useState(false);
  const settings = useSettings(sessionId);
  const categories = useCategories(sessionId);
  if (settings.isError || categories.isError)
    return (
      <EmptyState className="mb-6" title={t("setup.loadError")}>
        <Button
          variant="outline"
          onClick={() => {
            void settings.refetch();
            void categories.refetch();
          }}
        >
          {t("common.retry")}
        </Button>
      </EmptyState>
    );
  if (!settings.data || !categories.data) return <PageSkeleton />;
  const current = settings.data;
  const showForm = editing || current.manualKhrPerUsd == null;
  return (
    <Card className="mb-6">
      <header className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-semibold">{t("setup.title")}</h2>
        {!showForm && (
          <Button variant="outline" onClick={() => setEditing(true)}>
            <Pencil size={15} aria-hidden />
            {t("setup.edit")}
          </Button>
        )}
      </header>
      {showForm ? (
        <SettingsForm
          settings={current}
          sessionId={sessionId}
          onClose={() => setEditing(false)}
        />
      ) : (
        <dl className="grid gap-4 sm:grid-cols-3">
          {[
            [t("setup.rateUnit"), current.manualKhrPerUsd],
            [t("setup.salary"), "$" + salaryDollars(current.salaryPresetCents)],
            [t("setup.paydays"), current.paydayDays.join(" · ")],
          ].map(([label, value]) => (
            <div key={label}>
              <dt className="text-sm text-slate-600">{label}</dt>
              <dd className="mt-1 text-lg font-semibold tabular-nums">
                {value}
              </dd>
            </div>
          ))}
        </dl>
      )}
      <details className="mt-6 border-t border-slate-200 pt-4">
        <summary className="w-fit cursor-pointer py-1 text-sm font-semibold text-primary-700">
          {t("setup.categories")}
        </summary>
        <div className="mt-4 grid gap-5 sm:grid-cols-2">
          {(["INCOME", "EXPENSE"] as const).map((kind) => (
            <div key={kind}>
              <h3 className="mb-2 text-sm font-medium">
                {t(kind === "INCOME" ? "setup.income" : "setup.expense")}
              </h3>
              <ul className="flex flex-wrap gap-2">
                {categories.data
                  .filter((c) => c.kind === kind && !c.hidden)
                  .map((c) => (
                    <li
                      key={c.id}
                      className="rounded-md bg-slate-100 px-2 py-1 text-sm text-slate-700"
                    >
                      {c.name}
                    </li>
                  ))}
              </ul>
            </div>
          ))}
        </div>
      </details>
    </Card>
  );
}
