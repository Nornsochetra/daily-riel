"use client";
import Link from "next/link";
import { useT } from "@/i18n/useT";
import { EmptyState } from "@/components/ui/EmptyState";
export default function NotFound() {
  const t = useT();
  return (
    <main className="px-4 pt-24">
      <EmptyState title={t("missing.title")}>
        <Link
          href="/dashboard"
          className="font-semibold text-primary-700 underline"
        >
          {t("missing.back")}
        </Link>
      </EmptyState>
    </main>
  );
}
