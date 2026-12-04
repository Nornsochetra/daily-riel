"use client";
import { useT } from "@/i18n/useT";
import { validAmount, convertedAmount } from "@/lib/money";
import type { Currency } from "@/types/money";
interface Props {
  id: string;
  amount: string;
  currency: Currency;
  rate?: number | null;
  autoFocus?: boolean;
  onAmount: (s: string) => void;
  onCurrency: (c: Currency) => void;
}
export function AmountField({
  id,
  amount,
  currency,
  rate,
  autoFocus,
  onAmount,
  onCurrency,
}: Props) {
  const t = useT();
  const valid = validAmount(amount, currency);
  return (
    <div>
      <label className="field-label" htmlFor={id}>
        {t("income.amount")}
      </label>
      <div className="flex h-16 items-center gap-2 rounded-xl border border-slate-300 bg-white px-3 focus-within:ring-2 focus-within:ring-primary-600">
        <input
          id={id}
          required
          autoFocus={autoFocus}
          value={amount}
          onChange={(e) => onAmount(e.target.value)}
          inputMode={currency === "KHR" ? "numeric" : "decimal"}
          placeholder="0"
          aria-invalid={!!amount && !valid}
          aria-describedby={id + "-info"}
          className="w-0 min-w-0 flex-1 border-0 bg-transparent text-4xl font-bold tabular-nums focus-visible:outline-none"
        />
        <div
          role="group"
          aria-label={t("income.currency")}
          className="flex rounded-md bg-slate-100 p-1"
        >
          {(["USD", "KHR"] as Currency[]).map((c) => (
            <button
              type="button"
              key={c}
              aria-pressed={currency === c}
              onClick={() => onCurrency(c)}
              className="rounded px-2 py-2 text-xs font-bold aria-pressed:bg-primary-700 aria-pressed:text-white"
            >
              {c}
            </button>
          ))}
        </div>
      </div>
      <p id={id + "-info"} className="mt-2 text-sm text-primary-700">
        {amount && !valid
          ? t(currency === "KHR" ? "income.invalidKHR" : "income.invalidUSD")
          : rate
            ? (valid
                ? "≈ " + convertedAmount(amount, currency, rate) + " · "
                : "") + t("income.rate", { rate: rate.toLocaleString("en-US") })
            : ""}
      </p>
    </div>
  );
}
