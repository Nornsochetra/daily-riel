"use client";
import { useState } from "react";
import { ArrowUpRight, UserRound } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Modal } from "@/components/ui/Modal";
import { AccountSetup } from "@/components/setup/AccountSetup";
import { BackupImportCard } from "@/components/backup/BackupImportCard";
import { EmptyState } from "@/components/ui/EmptyState";
import { PageSkeleton } from "@/components/layout/PageSkeleton";
import { useAuth } from "@/hooks/useAuth";
import { useLocale } from "@/hooks/useLocale";
import { useT } from "@/i18n/useT";
import { formatAppDate } from "@/lib/appTime";
import { useAppToday } from "@/hooks/useAppToday";
import { BudgetOverview } from "@/components/dashboard/BudgetOverview";
export function AccountOverview() {
  const { user, sessionId, profileFailed, retryProfile } = useAuth();
  const t = useT();
  const { locale } = useLocale();
  const [open, setOpen] = useState(false);
  const [restoreNumber, setRestoreNumber] = useState(0);
  const today = useAppToday();
  return (
    <>
      <header className="mb-7 space-y-2">
        <p className="text-sm font-medium text-primary-700">
          <time dateTime={today}>{formatAppDate(today, locale)}</time>
        </p>
        <h1 className="text-4xl font-semibold tracking-tight">
          {t("nav.dashboard")}
        </h1>
      </header>
      {user && sessionId && (
        <BudgetOverview key={sessionId} sessionId={sessionId} />
      )}
      {user && sessionId && (
        <AccountSetup
          key={sessionId + ":" + restoreNumber}
          sessionId={sessionId}
        />
      )}
      {user ? (
        <Card>
          <h2 className="text-lg font-semibold">{t("account.title")}</h2>
          <div className="mt-6 flex flex-wrap items-center gap-4 border-t border-slate-100 pt-5">
            <span className="grid size-12 shrink-0 place-items-center rounded-xl bg-primary-50 text-primary-700">
              <UserRound size={23} aria-hidden />
            </span>
            <div className="min-w-0 flex-1">
              <p className="break-words font-semibold">{user.displayName}</p>
              <p className="break-all text-sm text-slate-600">{user.email}</p>
            </div>
            <Button variant="outline" onClick={() => setOpen(true)}>
              {t("account.open")}
              <ArrowUpRight size={16} aria-hidden />
            </Button>
          </div>
          {open && (
            <Modal
              title={t("account.details")}
              closeLabel={t("common.close")}
              onClose={() => setOpen(false)}
            >
              <dl className="space-y-4">
                {(
                  [
                    [t("account.name"), user.displayName],
                    [t("login.email"), user.email],
                    [t("account.id"), user.id],
                  ] as const
                ).map(([label, value]) => (
                  <div key={label}>
                    <dt className="text-sm text-slate-600">{label}</dt>
                    <dd className="break-words font-medium">{value}</dd>
                  </div>
                ))}
              </dl>
            </Modal>
          )}
        </Card>
      ) : profileFailed ? (
        <EmptyState title={t("account.error")}>
          <Button variant="outline" onClick={retryProfile}>
            {t("common.retry")}
          </Button>
        </EmptyState>
      ) : (
        <PageSkeleton />
      )}
      {user && sessionId && (
        <BackupImportCard
          key={sessionId}
          sessionId={sessionId}
          onImported={() => setRestoreNumber((n) => n + 1)}
        />
      )}
    </>
  );
}
