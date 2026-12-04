import type { Metadata } from "next";
import type { ReactNode } from "react";
import LocaleProvider from "@/providers/LocaleProvider";
import QueryProvider from "@/providers/QueryProvider";
import AuthProvider from "@/providers/AuthProvider";
import ToastProvider from "@/providers/ToastProvider";
import { appName, withBasePath } from "@/lib/utils";
import "@/app/globals.css";
export const metadata: Metadata = {
  title: appName,
  description: "Daily Riel personal money tracker",
  icons: { icon: withBasePath("/daily-riel.svg") },
};
export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en">
      <body>
        <LocaleProvider>
          <QueryProvider>
            <AuthProvider>
              <ToastProvider>{children}</ToastProvider>
            </AuthProvider>
          </QueryProvider>
        </LocaleProvider>
      </body>
    </html>
  );
}
