"use client";
import { Skeleton } from "@/components/ui/Skeleton";
import { useT } from "@/i18n/useT";
export function PageSkeleton() {
  const t = useT();
  return (
    <div role="status" className="w-full space-y-4">
      <span className="sr-only">{t("common.loading")}</span>
      <Skeleton className="w-2/5" />
      <Skeleton className="h-16 w-full" />
    </div>
  );
}
