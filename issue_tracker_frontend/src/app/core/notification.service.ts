import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

export type NotificationType = 'success' | 'error' | 'info' | 'warning';

export interface NotificationItem {
  id: string;
  type: NotificationType;
  title: string;
  message: string;
  details?: string;
  timeoutMs: number;
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private notificationsSubject = new BehaviorSubject<NotificationItem[]>([]);
  notifications$ = this.notificationsSubject.asObservable();

  success(title: string, message: string): void {
    this.push({ type: 'success', title, message, timeoutMs: 4000 });
  }

  info(title: string, message: string): void {
    this.push({ type: 'info', title, message, timeoutMs: 4000 });
  }

  warning(title: string, message: string): void {
    this.push({ type: 'warning', title, message, timeoutMs: 6000 });
  }

  error(title: string, error: unknown): void {
    const { message, details } = this.formatError(error);
    this.push({ type: 'error', title, message, details, timeoutMs: 8000 });
  }

  dismiss(id: string): void {
    const current = this.notificationsSubject.value;
    this.notificationsSubject.next(current.filter((n) => n.id !== id));
  }

  private push(input: Omit<NotificationItem, 'id'>): void {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
    const item: NotificationItem = { id, ...input };
    const current = this.notificationsSubject.value;
    this.notificationsSubject.next([item, ...current].slice(0, 5));
    if (item.timeoutMs > 0) {
      window.setTimeout(() => this.dismiss(id), item.timeoutMs);
    }
  }

  private formatError(error: unknown): { message: string; details?: string } {
    if (error instanceof HttpErrorResponse) {
      const statusLabel = error.status ? `HTTP ${error.status} ${error.statusText}` : 'Network error';
      const payload = error.error;
      if (payload && typeof payload === 'object') {
        const payloadRecord = payload as Record<string, unknown>;
        if (typeof payloadRecord['error'] === 'string') {
          return { message: payloadRecord['error'], details: statusLabel };
        }
        if (typeof payloadRecord['message'] === 'string') {
          return { message: payloadRecord['message'], details: statusLabel };
        }
        const fieldErrors = Object.entries(payloadRecord)
          .map(([key, value]) => `${key}: ${String(value)}`)
          .join(' | ');
        if (fieldErrors) {
          return { message: 'Validation failed.', details: `${statusLabel} - ${fieldErrors}` };
        }
      }
      if (typeof payload === 'string' && payload.trim().length > 0) {
        return { message: payload, details: statusLabel };
      }
      if (error.message) {
        return { message: error.message, details: statusLabel };
      }
      return { message: 'Request failed.', details: statusLabel };
    }

    if (error instanceof Error) {
      return { message: error.message };
    }

    if (typeof error === 'string' && error.trim().length > 0) {
      return { message: error };
    }

    return { message: 'Request failed.' };
  }
}
