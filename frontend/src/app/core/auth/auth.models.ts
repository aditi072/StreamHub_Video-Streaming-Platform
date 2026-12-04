// These mirror the backend DTOs, so TypeScript catches typos in field names.

/** Body for POST /api/v1/auth/register (backend: RegisterRequest) */
export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
}

/** Body for POST /api/v1/auth/login (backend: LoginRequest) */
export interface LoginRequest {
  email: string;
  password: string;
}

/** Response of POST /api/v1/auth/login (backend: AuthResponse) */
export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
}

/** Response of /register and GET /api/v1/users/me (backend: UserResponse) */
export interface User {
  id: number;
  username: string;
  email: string;
  role: 'USER' | 'CREATOR' | 'ADMIN';
  createdAt: string;
}
