import { ChevronLeft, ChevronRight } from "lucide-react";
import { useT } from "@/i18n/useT";
import { useLocale } from "@/hooks/useLocale";
import { Button } from "@/components/ui/Button";
import { formatAppMonth, shiftAppMonth } from "@/lib/appTime";
export function MonthPicker({
  month,
  thisMonth,
  setMonth,
}: {
  month: string;
  thisMonth: string;
  setMonth: (month: string) => void;
}) {
  const t = useT();
  const { locale } = useLocale();
  return (
    <div className="flex flex-wrap items-center gap-1">
      <Button
        variant="ghost"
        disabled={month === "0001-01"}
        aria-label={t("income.previous")}
        onClick={() => setMonth(shiftAppMonth(month, -1))}
      >
        <ChevronLeft size={18} />
      </Button>
      <span className="font-semibold">{formatAppMonth(month, locale)}</span>
      <Button
        variant="ghost"
        disabled={month >= thisMonth}
        aria-label={t("income.next")}
        onClick={() => setMonth(shiftAppMonth(month, 1))}
      >
        <ChevronRight size={18} />
      </Button>
      {month !== thisMonth && (
        <Button variant="outline" onClick={() => setMonth(thisMonth)}>
          {t("income.current")}
        </Button>
      )}
    </div>
  );
}
