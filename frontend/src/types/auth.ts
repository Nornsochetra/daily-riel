export interface LoginRequest {
  email: string;
  password: string;
}
export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
}
export interface UserResponse {
  id: number;
  email: string;
  displayName: string;
}
