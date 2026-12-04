import type { ReactNode } from "react";
import { ProtectedLayout } from "@/components/layout/ProtectedLayout";
export default function AppLayout({ children }: { children: ReactNode }) {
  return <ProtectedLayout>{children}</ProtectedLayout>;
}
