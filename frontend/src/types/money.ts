export type Currency = "USD" | "KHR";
export interface CategoryTotal {
  categoryId: number;
  name: string;
  totalUsdCents: string;
  percent: number;
}
