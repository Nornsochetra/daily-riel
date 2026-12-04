"use client";
import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { Navbar } from "@/components/layout/Navbar";
import { useAuth } from "@/hooks/useAuth";
import { useMounted } from "@/hooks/useMounted";
export function ProtectedLayout({
  children,
  adminOnly = false,
}: {
  children: ReactNode;
  adminOnly?: boolean;
}) {
  const mounted = useMounted();
  const { isAuthenticated, isAdmin } = useAuth();
  const router = useRouter();
  useEffect(() => {
    if (!mounted) return;
    if (!isAuthenticated) router.replace("/login");
    else if (adminOnly && !isAdmin) router.replace("/dashboard");
  }, [mounted, isAuthenticated, adminOnly, isAdmin, router]);
  if (!mounted || !isAuthenticated || (adminOnly && !isAdmin)) return null;
  return (
    <>
      <Navbar />
      <main className="mx-auto w-full max-w-5xl px-5 py-10 sm:py-14">
        {children}
      </main>
    </>
  );
}
