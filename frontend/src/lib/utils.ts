import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

export const cn = (...classes: ClassValue[]) => twMerge(clsx(classes));
export const appName = process.env.NEXT_PUBLIC_APP_NAME || "Daily Riel";
export const withBasePath = (path: string) =>
  (process.env.NEXT_PUBLIC_BASE_PATH || "") + path;
