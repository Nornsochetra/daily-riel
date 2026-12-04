import type { Currency, CategoryTotal } from "@/types/money";
export interface IncomeInput {
  receivedOn: string;
  categoryId: number;
  amount: string;
  currency: Currency;
  note: string;
}
export interface IncomeEntry extends IncomeInput {
  id: number;
  categoryName: string;
  khrPerUsd: number;
  amountUsdCents: string;
}
export interface IncomeMonth {
  month: string;
  totalUsdCents: string;
  byCategory: CategoryTotal[];
  entries: IncomeEntry[];
}
