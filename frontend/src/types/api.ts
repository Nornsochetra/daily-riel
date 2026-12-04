export type ApiCommon = {
  apiId: string | null;
  requestId: string;
  timestamp: string;
};
export interface ApiResponse<T> {
  status: { code: string; message: string };
  data: T;
  common: ApiCommon;
}
export interface ApiFailure {
  status: ApiResponse<never>["status"];
  common?: ApiCommon;
  error: {
    type: "AUTH" | "BUSINESS" | "VALIDATION";
    details: { field: string | null; message: string }[];
  };
}
export interface PaginatedData<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
