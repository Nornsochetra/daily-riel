import dayjs from "dayjs";
import utc from "dayjs/plugin/utc";
import timezone from "dayjs/plugin/timezone";
import type { Locale } from "@/i18n/locale";

dayjs.extend(utc);
dayjs.extend(timezone);
export const APP_TIMEZONE = "Asia/Phnom_Penh";
const khmerWeekdays = ["អាទិត្យ", "ចន្ទ", "អង្គារ", "ពុធ", "ព្រហស្បតិ៍", "សុក្រ", "សៅរ៍"];
const khmerMonths = [
  "មករា",
  "កុម្ភៈ",
  "មីនា",
  "មេសា",
  "ឧសភា",
  "មិថុនា",
  "កក្កដា",
  "សីហា",
  "កញ្ញា",
  "តុលា",
  "វិច្ឆិកា",
  "ធ្នូ",
];
function inAppZone(value: string | Date) {
  return typeof value === "string" && /^\d{4}-\d{2}-\d{2}$/.test(value)
    ? dayjs.tz(value + "T12:00:00", APP_TIMEZONE)
    : dayjs(value).tz(APP_TIMEZONE);
}
export function getAppDate(value: string | Date = new Date()) {
  return inAppZone(value).format("YYYY-MM-DD");
}

export function shiftAppMonth(month: string, delta: number) {
  return inAppZone(month + "-01")
    .add(delta, "month")
    .format("YYYY-MM");
}
export function formatAppMonth(month: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale === "km" ? "km-KH" : "en-GB", {
    month: "long",
    year: "numeric",
    timeZone: APP_TIMEZONE,
  }).format(inAppZone(month + "-01").toDate());
}
export function formatAppDate(value: string | Date, locale: Locale) {
  const date = inAppZone(value);
  if (locale === "km") {
    const label = `ថ្ងៃ${khmerWeekdays[date.day()]} ទី${date.date()} ខែ${khmerMonths[date.month()]} ឆ្នាំ${date.year()}`;
    return label.replace(/[0-9]/g, (digit) => "០១២៣៤៥៦៧៨៩"[Number(digit)]);
  }
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: APP_TIMEZONE,
    weekday: "long",
    year: "numeric",
    month: "long",
    day: "numeric",
  }).format(date.toDate());
}
