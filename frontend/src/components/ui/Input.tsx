import type { ComponentProps } from "react";
import { cn } from "@/lib/utils";
export function Input({ className, ...props }: ComponentProps<"input">) {
  return (
    <input
      className={cn(
        "h-12 w-full rounded-lg border border-slate-300 bg-white px-3.5 text-base text-slate-900 shadow-sm aria-[invalid=true]:border-red-600",
        className,
      )}
      {...props}
    />
  );
}
