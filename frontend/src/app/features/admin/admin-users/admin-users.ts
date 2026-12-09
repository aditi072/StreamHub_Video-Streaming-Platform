import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AdminUsersService } from '../../../core/admin/admin-users.service';
import { PageResponse, Role, User } from '../../../core/auth/auth.models';
import { AuthService, errorMessage } from '../../../core/auth/auth.service';
import { Navbar } from '../../../shared/navbar/navbar';

type SortField = 'username' | 'email' | 'role' | 'enabled' | 'createdAt';

/**
 * Admin > Users: a paged, sortable, searchable table of all users.
 * Admins can change a user's role and enable/disable them.
 * Route is protected by authGuard + adminGuard; the API by @PreAuthorize("hasRole('ADMIN')").
 */
@Component({
  selector: 'app-admin-users',
  imports: [DatePipe, Navbar],
  templateUrl: './admin-users.html',
  styleUrl: './admin-users.scss',
})
export class AdminUsers implements OnInit {
  private readonly api = inject(AdminUsersService);
  protected readonly auth = inject(AuthService);

  protected readonly roles: Role[] = ['USER', 'CREATOR', 'ADMIN'];
  protected readonly pageSizes = [5, 10, 20, 50];

  // What we ask the backend for. Changing any of these reloads the table.
  protected readonly page = signal(0);
  protected readonly size = signal(10);
  protected readonly sortField = signal<SortField>('createdAt');
  protected readonly sortDir = signal<'asc' | 'desc'>('desc');
  protected readonly search = signal('');

  // What the backend answered
  protected readonly result = signal<PageResponse<User> | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  /** id of the row being saved, to disable its controls meanwhile */
  protected readonly busyId = signal<number | null>(null);

  /** "Showing 11–20 of 37" */
  protected readonly rangeLabel = computed(() => {
    const r = this.result();
    if (!r || r.totalElements === 0) return 'No users';
    const from = r.page * r.size + 1;
    const to = from + r.content.length - 1;
    return `Showing ${from}–${to} of ${r.totalElements}`;
  });

  private searchTimer?: ReturnType<typeof setTimeout>;

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api
      .list({
        page: this.page(),
        size: this.size(),
        sort: `${this.sortField()},${this.sortDir()}`,
        search: this.search(),
      })
      .subscribe({
        next: (result) => {
          this.result.set(result);
          this.loading.set(false);
        },
        error: (err) => {
          this.error.set(errorMessage(err));
          this.loading.set(false);
        },
      });
  }

  /** Wait until typing pauses for 300 ms, then search from page 1. */
  protected onSearch(value: string): void {
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value);
      this.page.set(0);
      this.load();
    }, 300);
  }

  /** Click a column header: sort by it, or flip direction if it's already the sort column. */
  protected sortBy(field: SortField): void {
    if (this.sortField() === field) {
      this.sortDir.set(this.sortDir() === 'asc' ? 'desc' : 'asc');
    } else {
      this.sortField.set(field);
      this.sortDir.set('asc');
    }
    this.page.set(0);
    this.load();
  }

  protected ariaSort(field: SortField): 'ascending' | 'descending' | 'none' {
    if (this.sortField() !== field) return 'none';
    return this.sortDir() === 'asc' ? 'ascending' : 'descending';
  }

  protected goTo(page: number): void {
    this.page.set(page);
    this.load();
  }

  protected changeSize(value: string): void {
    this.size.set(Number(value));
    this.page.set(0);
    this.load();
  }

  protected changeRole(user: User, role: string): void {
    if (role === user.role) return;
    this.busyId.set(user.id);
    this.api.changeRole(user.id, role as Role).subscribe({
      next: (updated) => this.replaceRow(updated),
      error: (err) => this.failRow(err),
    });
  }

  protected toggleStatus(user: User): void {
    this.busyId.set(user.id);
    this.api.changeStatus(user.id, !user.enabled).subscribe({
      next: (updated) => this.replaceRow(updated),
      error: (err) => this.failRow(err),
    });
  }

  /** The signed-in admin can't demote or disable themselves (the backend refuses too). */
  protected isSelf(user: User): boolean {
    return user.id === this.auth.currentUser()?.id;
  }

  /** Swap the changed user into the current page without reloading everything. */
  private replaceRow(updated: User): void {
    const r = this.result();
    if (r) {
      this.result.set({ ...r, content: r.content.map((u) => (u.id === updated.id ? updated : u)) });
    }
    this.busyId.set(null);
  }

  private failRow(err: unknown): void {
    this.error.set(errorMessage(err));
    this.busyId.set(null);
    this.load();   // reload so the dropdown shows the real (unchanged) role again
  }
}
