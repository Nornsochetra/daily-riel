"use client";
import { useLocale } from "@/hooks/useLocale";
import { resolveMessage, type MessageKey } from "@/i18n/messages";
export function useT() {
  const { locale } = useLocale();
  return (key: MessageKey, values?: Record<string, string | number>) =>
    resolveMessage(locale, key, values);
}
