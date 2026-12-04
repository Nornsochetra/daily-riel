"use client";
import { useSyncExternalStore, useEffect, type ReactNode } from "react";
import { LocaleContext } from "@/hooks/useLocale";
import { detectBrowserLocale, type Locale } from "@/i18n/locale";

const key = "daily-riel.lang";
function getLocale(): Locale {
  const saved = localStorage.getItem(key);
  return saved === "km" || saved === "en" ? saved : detectBrowserLocale();
}
function subscribe(listener: () => void) {
  window.addEventListener("storage", listener);
  window.addEventListener(key, listener);
  return () => {
    window.removeEventListener("storage", listener);
    window.removeEventListener(key, listener);
  };
}
function setLocale(locale: Locale) {
  localStorage.setItem(key, locale);
  window.dispatchEvent(new Event(key));
}
export default function LocaleProvider({ children }: { children: ReactNode }) {
  const locale = useSyncExternalStore(
    subscribe,
    getLocale,
    () => "en" as const,
  );
  useEffect(() => {
    document.documentElement.lang = locale;
  }, [locale]);
  return (
    <LocaleContext.Provider value={{ locale, setLocale }}>
      {children}
    </LocaleContext.Provider>
  );
}
