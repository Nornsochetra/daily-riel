import { LoaderCircle } from "lucide-react";
import { cn } from "@/lib/utils";
import type { ComponentProps } from "react";
const variants = {
  primary: "bg-primary-700 text-white hover:bg-primary-800",
  outline: "border border-slate-300 bg-white text-slate-800 hover:bg-slate-50",
  ghost: "text-primary-700 hover:bg-primary-50",
};
type Props = ComponentProps<"button"> & {
  variant?: keyof typeof variants;
  loading?: boolean;
};
export function Button({
  variant = "primary",
  loading,
  disabled,
  type = "button",
  className,
  children,
  ...props
}: Props) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={cn(
        "inline-flex min-h-11 items-center justify-center gap-2 rounded-lg px-4 text-sm font-semibold transition-colors disabled:cursor-wait disabled:opacity-60",
        variants[variant],
        className,
      )}
      {...props}
    >
      {loading && <LoaderCircle className="size-4 animate-spin" aria-hidden />}
      {children}
    </button>
  );
}
