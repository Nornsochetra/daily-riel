import type { ReactNode } from "react";
import { ProtectedLayout } from "@/components/layout/ProtectedLayout";
export default function AdminLayout({ children }: { children: ReactNode }) {
  return <ProtectedLayout adminOnly>{children}</ProtectedLayout>;
}
