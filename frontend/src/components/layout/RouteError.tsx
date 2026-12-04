"use client";
import { EmptyState } from "@/components/ui/EmptyState";
import { Button } from "@/components/ui/Button";
import { useT } from "@/i18n/useT";
export function RouteError({ reset }: { reset: () => void }) {
  const t = useT();
  return (
    <EmptyState title={t("common.error")}>
      <Button variant="outline" onClick={reset}>
        {t("common.retry")}
      </Button>
    </EmptyState>
  );
}
