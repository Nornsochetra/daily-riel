"use client";
import { useSyncExternalStore } from "react";
import { getAppDate } from "@/lib/appTime";

function subscribe(notify: () => void) {
  let timer: ReturnType<typeof setTimeout>;
  function schedule() {
    clearTimeout(timer);
    notify();
    const tomorrow = Date.parse(getAppDate() + "T00:00:00+07:00") + 86_400_000;
    timer = setTimeout(schedule, Math.max(1, tomorrow - Date.now() + 25));
  }
  schedule();
  document.addEventListener("visibilitychange", schedule);
  return () => {
    clearTimeout(timer);
    document.removeEventListener("visibilitychange", schedule);
  };
}
export const useAppToday = () =>
  useSyncExternalStore(subscribe, getAppDate, getAppDate);
