import { ExpenseScreen } from "@/components/expense/ExpenseScreen";
export default async function ExpensesPage({
  searchParams,
}: {
  searchParams: Promise<{ add?: string }>;
}) {
  return <ExpenseScreen openAdd={(await searchParams).add === "1"} />;
}
