import { useT } from "@/i18n/useT";
import { useLocale } from "@/hooks/useLocale";
import { formatAppDate } from "@/lib/appTime";
import { dollars } from "@/lib/money";
import {
  liveGroups,
  deferredGroups,
  legacyGroups,
  type BackupPreview,
} from "@/types/backup";
export function BackupSummary({ preview: p }: { preview: BackupPreview }) {
  const t = useT();
  const { locale } = useLocale();
  const deferred = deferredGroups.filter((key) => p.deferred[key] > 0);
  return (
    <div className="space-y-4 text-sm">
      <p className="text-slate-600">
        {t("backup.exported", {
          date: formatAppDate(p.exportedAt, locale),
          version: p.schemaVersion,
        })}
      </p>
      <table className="w-full text-left">
        <thead className="border-b border-slate-300 text-slate-600">
          <tr>
            <th className="py-2">{t("backup.records")}</th>
            <th className="text-right">{t("backup.account")}</th>
            <th className="text-right">{t("backup.incoming")}</th>
          </tr>
        </thead>
        <tbody>
          {liveGroups.map((key) => (
            <tr key={key} className="border-b border-slate-100">
              <th className="py-1.5 font-medium">{t(`backup.${key}`)}</th>
              <td className="text-right tabular-nums">{p.existing[key]}</td>
              <td className="text-right font-semibold tabular-nums">
                {p.incoming[key]}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <div className="space-y-1">
        <p className="font-semibold">
          {t("backup.totals", {
            income: dollars(p.incomeUsdCents),
            expenses: dollars(p.expenseUsdCents),
          })}
        </p>
        <p className="text-slate-600">
          {t("backup.settings", {
            days: p.paydayDays.join(" / "),
            salary: dollars(p.salaryPresetCents),
            rate: p.khrPerUsd.toLocaleString(locale),
          })}
        </p>
      </div>
      {p.schemaVersion < 4 && (
        <div>
          <h3 className="font-semibold">{t("backup.legacy")}</h3>
          <ul>
            {legacyGroups.map((key) => (
              <li key={key}>
                {t(`backup.${key}`)} · {p.legacy[key] ?? 0}
              </li>
            ))}
          </ul>
        </div>
      )}
      {deferred.length > 0 && (
        <section className="rounded-lg bg-slate-50 p-3">
          <h3 className="font-semibold">{t("backup.deferred")}</h3>
          <ul className="my-2 grid grid-cols-2 gap-x-2">
            {deferred.map((key) => (
              <li key={key}>
                {t(`backup.${key}`)} · {p.deferred[key]}
              </li>
            ))}
          </ul>
          <p className="text-slate-600">{t("backup.deferredHint")}</p>
        </section>
      )}
      <p className="rounded-lg bg-amber-50 p-3 text-amber-950">
        {t("backup.warning")} {p.replacesSource && t("backup.replaceSource")}
      </p>
    </div>
  );
}
