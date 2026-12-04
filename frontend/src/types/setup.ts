export interface AccountSettings {
  paydayDays: [number, number];
  salaryPresetCents: number;
  manualKhrPerUsd: number | null;
  rateMode: "MANUAL";
}
export interface SettingsRequest {
  paydayDays: [number, number];
  salaryPresetCents: number;
  manualKhrPerUsd: number;
}
export interface Category {
  id: number;
  kind: "INCOME" | "EXPENSE";
  name: string;
  icon: string;
  sortOrder: number;
  hidden: boolean;
}
