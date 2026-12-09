import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService, errorMessage } from '../../core/auth/auth.service';
import { Navbar } from '../../shared/navbar/navbar';

/**
 * "My profile": GET /api/v1/users/me to fill the form, PUT /api/v1/users/me to save.
 * Email and role are shown but not editable (only an admin can change a role).
 */
@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule, DatePipe, Navbar],
  templateUrl: './profile.html',
  styleUrl: './profile.scss',
})
export class Profile implements OnInit {
  protected readonly auth = inject(AuthService);

  /** Same rules as the backend's UpdateProfileRequest. */
  protected readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    fullName: ['', [Validators.maxLength(100)]],
  });

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly saved = signal(false);

  ngOnInit(): void {
    this.auth.loadCurrentUser().subscribe({
      next: (user) => {
        // Put the current values into the form
        this.form.setValue({ username: user.username, fullName: user.fullName ?? '' });
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.saved.set(false);
    this.error.set(null);

    const { username, fullName } = this.form.getRawValue();
    this.auth.updateProfile({ username, fullName: fullName || null }).subscribe({
      next: (user) => {
        this.form.setValue({ username: user.username, fullName: user.fullName ?? '' });
        this.form.markAsPristine();   // the Save button greys out again until the next change
        this.saving.set(false);
        this.saved.set(true);
      },
      error: (err) => {
        this.error.set(errorMessage(err));
        this.saving.set(false);
      },
    });
  }

  protected hasError(field: 'username' | 'fullName', rule: string): boolean {
    const control = this.form.controls[field];
    return control.touched && control.hasError(rule);
  }
}
