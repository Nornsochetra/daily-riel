import { LayoutDashboard, Banknote, Receipt } from "lucide-react";
import type { MessageKey } from "@/i18n/messages";
export const navigation = [
  { href: "/dashboard", labelKey: "nav.dashboard", icon: LayoutDashboard },
  { href: "/income", labelKey: "income.title", icon: Banknote },
  { href: "/expenses", labelKey: "expense.title", icon: Receipt },
] as const satisfies ReadonlyArray<{
  href: string;
  labelKey: MessageKey;
  icon: typeof LayoutDashboard;
}>;
