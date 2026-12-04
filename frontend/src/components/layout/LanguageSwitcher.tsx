"use client";
import { Languages } from "lucide-react";
import { useLocale } from "@/hooks/useLocale";
import { LOCALES, type Locale } from "@/i18n/locale";
import { useT } from "@/i18n/useT";
export function LanguageSwitcher() {
  const { locale, setLocale } = useLocale();
  const t = useT();
  return (
    <label className="inline-flex items-center gap-2 text-sm text-slate-700">
      <Languages size={16} aria-hidden />
      <span className="sr-only">{t("common.language")}</span>
      <select
        className="min-h-10 rounded-md bg-transparent pr-1 font-medium"
        value={locale}
        onChange={(e) => setLocale(e.target.value as Locale)}
      >
        {LOCALES.map((l) => (
          <option key={l.code} value={l.code} lang={l.code}>
            {l.native}
          </option>
        ))}
      </select>
    </label>
  );
}
