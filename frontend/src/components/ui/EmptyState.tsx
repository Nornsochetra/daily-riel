import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
export function EmptyState({
  title,
  children,
  className,
}: {
  title: string;
  children?: ReactNode;
  className?: string;
}) {
  return (
    <section
      className={cn(
        "mx-auto max-w-lg space-y-5 rounded-xl border border-slate-200 bg-white p-8 text-center",
        className,
      )}
    >
      <h2 className="text-xl font-semibold">{title}</h2>
      {children}
    </section>
  );
}
