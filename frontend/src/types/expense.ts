import type { Currency, CategoryTotal } from "@/types/money";
export interface ExpenseInput {
  spentOn: string;
  categoryId: number;
  amount: string;
  currency: Currency;
  note: string;
  favouriteId: number | null;
}
export interface ExpenseEntry extends ExpenseInput {
  id: number;
  categoryName: string;
  khrPerUsd: number;
  amountUsdCents: string;
}
export interface ExpenseMonth {
  month: string;
  totalUsdCents: string;
  todayUsdCents: string;
  byCategory: CategoryTotal[];
  entries: ExpenseEntry[];
}
export interface FavouriteInput {
  name: string;
  categoryId: number;
  amount: string;
  currency: Currency;
}
export interface Favourite extends FavouriteInput {
  id: number;
  sortOrder: number;
}
