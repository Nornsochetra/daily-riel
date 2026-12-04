"use client";
import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { useT } from "@/i18n/useT";
import { useToast } from "@/hooks/useToast";
import { getApiErrorMessage } from "@/lib/apiError";
import { useSaveSettings } from "@/services/setupService";
import type { AccountSettings } from "@/types/setup";

const days = Array.from({ length: 28 }, (_, i) => i + 1);
export function salaryDollars(cents: number) {
  const value = String(cents).padStart(3, "0");
  return value.slice(0, -2) + "." + value.slice(-2);
}

export function SettingsForm({
  settings,
  sessionId,
  onClose,
}: {
  settings: AccountSettings;
  sessionId: string;
  onClose: () => void;
}) {
  const t = useT();
  const toast = useToast();
  const save = useSaveSettings(sessionId);
  const [error, setError] = useState("");
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (save.isPending) return;
    const data = new FormData(event.currentTarget);
    const first = Number(data.get("firstPayday")),
      second = Number(data.get("secondPayday"));
    if (first === second) {
      setError(t("setup.different"));
      return;
    }
    const [whole, fraction = ""] = String(data.get("salary")).split(".");
    const cents = Number(whole + fraction.padEnd(2, "0"));
    if (!Number.isSafeInteger(cents) || cents <= 0) {
      setError(t("setup.invalidSalary"));
      return;
    }
    setError("");
    try {
      await save.mutateAsync({
        paydayDays: [first, second],
        salaryPresetCents: cents,
        manualKhrPerUsd: Number(data.get("rate")),
      });
      toast(t("setup.saved"), "success");
      onClose();
    } catch (err) {
      setError(getApiErrorMessage(err, t("common.error")));
    }
  }
  return (
    <form onSubmit={submit} onChange={() => setError("")} className="space-y-5">
      <fieldset
        disabled={save.isPending}
        className="grid min-w-0 gap-5 sm:grid-cols-2"
      >
        <div>
          <label htmlFor="setup-rate" className="field-label">
            {t("setup.rate")}
          </label>
          <Input
            type="number"
            inputMode="numeric"
            id="setup-rate"
            name="rate"
            required
            min="1"
            step="1"
            max="2147483647"
            defaultValue={settings.manualKhrPerUsd ?? ""}
            placeholder={t("setup.rateExample")}
            aria-describedby="rate-help"
          />
          <p id="rate-help" className="mt-1.5 text-sm text-slate-600">
            {t("setup.rateUnit")}
          </p>
        </div>
        <div>
          <label htmlFor="setup-salary" className="field-label">
            {t("setup.salary")}
          </label>
          <Input
            id="setup-salary"
            name="salary"
            inputMode="decimal"
            required
            pattern="([0-9]+(\.[0-9]{1,2})?|\.[0-9]{1,2})"
            defaultValue={salaryDollars(settings.salaryPresetCents)}
            aria-describedby="salary-help"
          />
          <p id="salary-help" className="mt-1.5 text-sm text-slate-600">
            {t("setup.salaryHint")}
          </p>
        </div>
        {(["first", "second"] as const).map((which, i) => (
          <div key={which}>
            <label className="field-label" htmlFor={"setup-" + which}>
              {t(which === "first" ? "setup.first" : "setup.second")}
            </label>
            <select
              id={"setup-" + which}
              name={which + "Payday"}
              defaultValue={settings.paydayDays[i]}
              className="h-12 w-full rounded-lg border border-slate-300 bg-white px-3"
            >
              {days.map((day) => (
                <option key={day} value={day}>
                  {day}
                </option>
              ))}
            </select>
          </div>
        ))}
      </fieldset>
      {error && (
        <p role="alert" className="field-error">
          {error}
        </p>
      )}
      <div className="flex flex-wrap gap-2">
        <Button type="submit" loading={save.isPending}>
          {t("setup.save")}
        </Button>
        {settings.manualKhrPerUsd != null && (
          <Button variant="ghost" onClick={onClose} disabled={save.isPending}>
            {t("setup.cancel")}
          </Button>
        )}
      </div>
    </form>
  );
}
