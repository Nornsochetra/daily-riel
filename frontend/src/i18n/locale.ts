export const LOCALES = [
  { code: "en", native: "English" },
  { code: "km", native: "ខ្មែរ" },
] as const;
export type Locale = (typeof LOCALES)[number]["code"];
export function detectBrowserLocale(): Locale {
  return typeof navigator !== "undefined" &&
    navigator.language.split("-")[0] === "km"
    ? "km"
    : "en";
}
