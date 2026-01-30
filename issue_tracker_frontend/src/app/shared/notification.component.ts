import { Component } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [NgFor, NgIf, AsyncPipe],
  template: `
    <div class="toast-stack" aria-live="polite">
      <article
        class="toast"
        *ngFor="let note of notifications.notifications$ | async"
        [class.toast-success]="note.type === 'success'"
        [class.toast-error]="note.type === 'error'"
        [class.toast-warning]="note.type === 'warning'"
        [class.toast-info]="note.type === 'info'"
      >
        <header class="toast-header">
          <strong>{{ note.title }}</strong>
          <button class="toast-close" type="button" (click)="notifications.dismiss(note.id)">
            ×
          </button>
        </header>
        <p class="toast-message">{{ note.message }}</p>
        <p class="toast-details" *ngIf="note.details">{{ note.details }}</p>
      </article>
    </div>
  `,
  styles: [
    `
      .toast-stack {
        position: fixed;
        top: 24px;
        right: 24px;
        display: grid;
        gap: 12px;
        max-width: min(380px, 90vw);
        z-index: 1000;
      }

      .toast {
        background: #ffffff;
        border-radius: 16px;
        padding: 14px 16px 12px;
        box-shadow: 0 12px 30px rgba(15, 23, 42, 0.14);
        border: 1px solid #e8e1d4;
        display: grid;
        gap: 6px;
        animation: toast-in 0.2s ease-out;
      }

      .toast-success {
        border-left: 4px solid #16a34a;
      }

      .toast-error {
        border-left: 4px solid #dc2626;
      }

      .toast-warning {
        border-left: 4px solid #f59e0b;
      }

      .toast-info {
        border-left: 4px solid #0f7a6f;
      }

      .toast-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 12px;
        font-size: 14px;
      }

      .toast-message {
        margin: 0;
        font-size: 14px;
      }

      .toast-details {
        margin: 0;
        font-size: 12px;
        color: #6b6b75;
      }

      .toast-close {
        background: transparent;
        border: none;
        font-size: 18px;
        line-height: 1;
        cursor: pointer;
        color: #6b6b75;
      }

      @keyframes toast-in {
        from {
          transform: translateY(-6px);
          opacity: 0;
        }
        to {
          transform: translateY(0);
          opacity: 1;
        }
      }
    `
  ]
})
export class NotificationComponent {
  constructor(public notifications: NotificationService) {}
}
