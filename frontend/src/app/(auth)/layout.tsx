"use client";
import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { Brand } from "@/components/layout/Brand";
import { LanguageSwitcher } from "@/components/layout/LanguageSwitcher";
import { useAuth } from "@/hooks/useAuth";
import { useMounted } from "@/hooks/useMounted";
export default function AuthLayout({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth();
  const mounted = useMounted();
  const router = useRouter();
  useEffect(() => {
    if (mounted && isAuthenticated) router.replace("/dashboard");
  }, [mounted, isAuthenticated, router]);
  if (mounted && isAuthenticated) return null;
  return (
    <div className="flex min-h-svh flex-col">
      <header className="mx-auto flex w-full max-w-6xl items-center justify-between px-5 py-5 sm:px-8">
        <Brand />
        <LanguageSwitcher />
      </header>
      <main className="flex flex-1 items-center justify-center px-4 pb-20 pt-6">
        {children}
      </main>
    </div>
  );
}
