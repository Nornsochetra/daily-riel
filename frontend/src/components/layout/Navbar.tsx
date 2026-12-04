"use client";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { LogOut } from "lucide-react";
import { Brand } from "@/components/layout/Brand";
import { LanguageSwitcher } from "@/components/layout/LanguageSwitcher";
import { Button } from "@/components/ui/Button";
import { navigation } from "@/config/navigation";
import { useAuth } from "@/hooks/useAuth";
import { useT } from "@/i18n/useT";
import { cn } from "@/lib/utils";
export function Navbar() {
  const t = useT();
  const path = usePathname();
  const { signOut, signingOut } = useAuth();
  return (
    <header className="border-b border-slate-200 bg-white">
      <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-x-4 px-5 py-3">
        <Link href="/dashboard">
          <Brand />
        </Link>
        <nav
          aria-label={t("nav.main")}
          className="order-last flex w-full gap-2 pt-2 sm:order-none sm:mr-auto sm:w-auto sm:pl-4 sm:pt-0"
        >
          {navigation.map(({ href, labelKey, icon: Icon }) => (
            <Link
              key={href}
              href={href}
              aria-current={path === href ? "page" : undefined}
              className={cn(
                "flex items-center gap-2 rounded-lg px-3 py-2 text-sm",
                path === href && "bg-primary-50 font-semibold text-primary-800",
              )}
            >
              <Icon size={16} aria-hidden />
              {t(labelKey)}
            </Link>
          ))}
        </nav>
        <div className="flex items-center gap-2 sm:gap-4">
          <LanguageSwitcher />
          <Button
            variant="ghost"
            aria-label={t("nav.signOut")}
            title={t("nav.signOut")}
            onClick={signOut}
            loading={signingOut}
            className="px-2"
          >
            <LogOut size={17} aria-hidden />
            <span className="hidden sm:inline">{t("nav.signOut")}</span>
          </Button>
        </div>
      </div>
    </header>
  );
}
