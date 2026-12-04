import type { Currency } from "@/types/money";

export function formatFavouriteAmount({
  amount,
  currency,
}: {
  amount: string;
  currency: Currency;
}) {
  if (currency === "KHR") return BigInt(amount).toLocaleString("en-US") + " ៛";
  const [whole, fraction = ""] = amount.split(".");
  return dollars(BigInt(whole + fraction.padEnd(2, "0")));
}

export function dollars(cents: string | number | bigint) {
  const value = BigInt(cents);
  const digits = (value < 0n ? -value : value).toString().padStart(3, "0");
  return (
    (value < 0n ? "−$" : "$") +
    BigInt(digits.slice(0, -2)).toLocaleString("en-US") +
    "." +
    digits.slice(-2)
  );
}
export function validAmount(amount: string, currency: Currency) {
  const pattern =
    currency === "KHR" ? /^\d{1,16}$/ : /^\d{0,16}(?:\.\d{1,2})?$/;
  return pattern.test(amount) && /[1-9]/.test(amount);
}
export function convertedAmount(
  amount: string,
  currency: Currency,
  rate: number,
) {
  if (!validAmount(amount, currency)) return "";
  const r = BigInt(rate);
  if (currency === "KHR")
    return dollars((BigInt(amount) * 200n + r) / (2n * r));
  const [whole, fraction = ""] = amount.split(".");
  const cents = BigInt(whole + fraction.padEnd(2, "0"));
  return (((cents * r) / 10000n) * 100n).toLocaleString("en-US") + " ៛";
}
