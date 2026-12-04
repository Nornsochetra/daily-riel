import { cn } from "@/lib/utils";
export function Skeleton({ className }: { className?: string }) {
  return (
    <div
      aria-hidden
      className={cn(
        "h-5 rounded-md bg-slate-200 motion-safe:animate-pulse",
        className,
      )}
    />
  );
}
