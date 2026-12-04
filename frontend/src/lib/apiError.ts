import axios from "axios";
import type { ApiFailure } from "@/types/api";

function failure(error: unknown) {
  return axios.isAxiosError<ApiFailure>(error)
    ? error.response?.data
    : undefined;
}
export function getFieldErrors(error: unknown): Record<string, string> {
  const payload = failure(error);
  if (payload?.error?.type !== "VALIDATION") return {};
  return Object.fromEntries(
    payload.error.details
      .filter((d) => d.field)
      .map((d) => [d.field, d.message]),
  );
}
export function getApiErrorMessage(error: unknown, fallback: string) {
  const payload = failure(error);
  return (
    payload?.error?.details?.[0]?.message ||
    payload?.status?.message ||
    fallback
  );
}
export function isInvalidLogin(error: unknown) {
  return failure(error)?.status?.code === "INVALID_CREDENTIALS";
}

export function getApiErrorCode(error: unknown) {
  return failure(error)?.status?.code;
}
