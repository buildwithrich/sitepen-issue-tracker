import { Component } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { AsyncPipe, NgIf } from '@angular/common';
import { AuthService } from './core/auth.service';
import { NotificationComponent } from './shared/notification.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, NgIf, AsyncPipe, NotificationComponent],
  template: `
    <app-notifications></app-notifications>
    <div class="app-shell">
      <header class="app-header">
        <div class="logo">Issue Tracker</div>
        <nav class="nav">
          <a routerLink="/projects">Projects</a>
          <button *ngIf="auth.isAuthenticated()" class="ghost" (click)="logout()">Logout</button>
          <a *ngIf="!auth.isAuthenticated()" routerLink="/login" class="ghost">Login</a>
        </nav>
      </header>
      <main class="app-main">
        <router-outlet></router-outlet>
      </main>
    </div>
  `
})
export class AppComponent {
  constructor(public auth: AuthService, private router: Router) {}

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
