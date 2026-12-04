import { useState, type FormEvent } from "react";
import { useT } from "@/i18n/useT";
import { useStartingMoney } from "@/services/dashboardService";
import { Modal } from "@/components/ui/Modal";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { getApiErrorMessage } from "@/lib/apiError";
export function StartingMoneyDialog({
  sessionId,
  date,
  cents,
  close,
}: {
  sessionId: string;
  date: string;
  cents: string;
  close: () => void;
}) {
  const t = useT();
  const change = useStartingMoney(sessionId);
  const digits = cents.padStart(3, "0");
  const [amount, setAmount] = useState(
    cents === "0" ? "" : digits.slice(0, -2) + "." + digits.slice(-2),
  );
  const [whole, fraction = ""] = amount.split(".");
  const newCents = /^(?:\d{1,14}(?:\.\d{0,2})?|\.\d{1,2})$/.test(amount)
    ? BigInt(whole + fraction.padEnd(2, "0"))
    : null;
  const valid =
    newCents !== null &&
    newCents <= 9007199254740991n &&
    newCents !== BigInt(cents);
  async function save(e: FormEvent) {
    e.preventDefault();
    if (!valid || change.isPending) return;
    try {
      await change.mutateAsync({ date, amountCents: newCents.toString() });
      close();
    } catch {
      /* The mutation error is shown in the form. */
    }
  }
  return (
    <Modal
      title={t("budget.editOpening")}
      closeLabel={t("common.close")}
      onClose={() => {
        if (!change.isPending) close();
      }}
    >
      <form onSubmit={save} className="space-y-5">
        <p className="text-sm text-slate-600">{t("budget.openingHint")}</p>
        <div>
          <label className="field-label" htmlFor="opening-amount">
            {t("budget.openingLabel")}
          </label>
          <Input
            id="opening-amount"
            autoFocus
            inputMode="decimal"
            placeholder="0.00"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
        </div>
        {change.isError && (
          <p role="alert" className="field-error">
            {getApiErrorMessage(change.error, t("common.error"))}
          </p>
        )}
        <Button type="submit" disabled={!valid} loading={change.isPending}>
          {t("budget.saveOpening")}
        </Button>
      </form>
    </Modal>
  );
}
