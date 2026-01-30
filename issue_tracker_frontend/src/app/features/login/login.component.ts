import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { NotificationService } from '../../core/notification.service';
import { NgIf } from '@angular/common';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, NgIf],
  template: `
    <section class="card auth-card">
      <h1>{{ isSignup ? 'Create account' : 'Welcome back' }}</h1>
      <p class="muted">{{ isSignup ? 'Start tracking issues across projects.' : 'Sign in to continue.' }}</p>

      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>Email
          <input type="email" formControlName="email" placeholder="you@company.com" />
        </label>
        <label>Password
          <input type="password" formControlName="password" placeholder="••••••••" />
        </label>
        <label *ngIf="isSignup">Display name
          <input type="text" formControlName="displayName" placeholder="Jane Doe" />
        </label>
        <button type="submit" [disabled]="form.invalid">{{ isSignup ? 'Sign up' : 'Sign in' }}</button>
      </form>

      <button class="ghost" type="button" (click)="toggle()">
        {{ isSignup ? 'Already have an account? Sign in' : 'Need an account? Sign up' }}
      </button>

      <div class="hint">
        Demo accounts: admin&#64;issue.local / password123
      </div>
    </section>
  `
})
export class LoginComponent {
  private fb = inject(FormBuilder);
  isSignup = false;
  form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    displayName: ['']
  });

  constructor(
    private auth: AuthService,
    private router: Router,
    private notifications: NotificationService
  ) {}

  toggle(): void {
    this.isSignup = !this.isSignup;
    if (!this.isSignup) {
      this.form.patchValue({ displayName: '' });
    }
  }

  submit(): void {
    const { email, password, displayName } = this.form.value;
    if (!email || !password) {
      return;
    }
    const request$ = this.isSignup
      ? this.auth.signup(email, password, displayName || 'User')
      : this.auth.login(email, password);

    request$.subscribe({
      next: () => {
        this.notifications.success('Welcome', 'Signed in successfully.');
        this.router.navigate(['/projects']);
      },
      error: (error) => this.notifications.error('Authentication failed', error)
    });
  }
}
