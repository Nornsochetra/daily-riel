export const liveGroups = [
  "incomeCategories",
  "expenseCategories",
  "favourites",
  "incomes",
  "expenses",
  "startingMoney",
] as const;
export const deferredGroups = [
  "goals",
  "goalEntries",
  "loans",
  "paybacks",
] as const;
export const legacyGroups = ["periods", "billTemplates"] as const;
export interface BackupPreview {
  previewId: string;
  exportedAt: string;
  schemaVersion: number;
  paydayDays: number[];
  salaryPresetCents: number;
  khrPerUsd: number;
  incomeUsdCents: string;
  expenseUsdCents: string;
  incoming: Record<(typeof liveGroups)[number], number>;
  existing: Record<(typeof liveGroups)[number], number>;
  deferred: Record<(typeof deferredGroups)[number], number>;
  legacy: Partial<Record<(typeof legacyGroups)[number], number>>;
  replacesSource: boolean;
}
