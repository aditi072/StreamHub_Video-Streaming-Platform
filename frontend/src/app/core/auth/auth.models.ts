// These mirror the backend DTOs, so TypeScript catches typos in field names.

export type Role = 'USER' | 'CREATOR' | 'ADMIN';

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

/** Response of /auth/login and /auth/refresh (backend: AuthResponse) */
export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  refreshToken: string;
  refreshExpiresInSeconds: number;
}

/** Response of /register, GET/PUT /api/v1/users/me and the admin APIs (backend: UserResponse) */
export interface User {
  id: number;
  username: string;
  fullName: string | null;
  email: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
  updatedAt: string | null;
}

/** Body for PUT /api/v1/users/me (backend: UpdateProfileRequest) */
export interface UpdateProfileRequest {
  username: string;
  fullName: string | null;
}

/** One page of results (backend: common/dto/PageResponse) */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
