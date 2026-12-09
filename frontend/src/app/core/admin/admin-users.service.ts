import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse, Role, User } from '../auth/auth.models';

export interface UserListQuery {
  page: number;          // 0-based
  size: number;
  sort: string;
  search?: string;
}

/** Calls the backend's /api/v1/admin/users endpoints (AdminUserController). */
@Injectable({ providedIn: 'root' })
export class AdminUsersService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/admin/users`;

  list(query: UserListQuery): Observable<PageResponse<User>> {
    // HttpParams builds ?page=0&size=10&sort=createdAt,desc&search=...
    let params = new HttpParams().set('page', query.page).set('size', query.size).set('sort', query.sort);
    if (query.search?.trim()) {
      params = params.set('search', query.search.trim());
    }
    return this.http.get<PageResponse<User>>(this.url, { params });
  }

  changeRole(id: number, role: Role): Observable<User> {
    return this.http.patch<User>(`${this.url}/${id}/role`, { role });
  }

  changeStatus(id: number, enabled: boolean): Observable<User> {
    return this.http.patch<User>(`${this.url}/${id}/status`, { enabled });
  }
}
