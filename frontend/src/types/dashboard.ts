import type { Currency } from "@/types/money";
export interface BudgetDay {
  date: string;
  limitCents: string;
  spentCents: string;
}
export interface Dashboard {
  date: string;
  month: { incomeCents: string; expenseCents: string; balanceCents: string };
  period: {
    start: string;
    end: string;
    nextPayday: string;
    daysLeft: number;
    incomeCents: string;
    expenseCents: string;
    startingCents: string;
    savedCents: string;
    returnedCents: string;
    netLoanCents: string;
    remainingCents: string;
    poolCents: string;
    limitCents: string;
    spentTodayCents: string;
    leftTodayCents: string;
    approxKhr: string | null;
    overBudgetCents: string;
    nearLimit: boolean;
    needsIncome: boolean;
    manualOpeningTodayCents: string;
  };
  paydayReminder: boolean;
  days: BudgetDay[];
}
export interface EntryDraft {
  kind: "INCOME" | "EXPENSE";
  id?: number;
  date: string;
  amount: string;
  currency: Currency;
}
export interface BudgetPreview {
  beforeCents: string;
  afterCents: string;
}
