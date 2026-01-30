import { Component, EventEmitter, Input, Output } from '@angular/core';
import { NgIf } from '@angular/common';

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [NgIf],
  template: `
    <div class="modal-backdrop" *ngIf="open" (click)="onCancel()"></div>
    <div class="modal" *ngIf="open" role="dialog" aria-modal="true">
      <h3>{{ title }}</h3>
      <p class="muted">{{ message }}</p>
      <div class="modal-actions">
        <button class="ghost" type="button" (click)="onCancel()">{{ cancelLabel }}</button>
        <button type="button" (click)="onConfirm()">{{ confirmLabel }}</button>
      </div>
    </div>
  `
})
export class ConfirmDialogComponent {
  @Input() open = false;
  @Input() title = 'Are you sure?';
  @Input() message = 'This action cannot be undone.';
  @Input() confirmLabel = 'Confirm';
  @Input() cancelLabel = 'Cancel';

  @Output() confirmed = new EventEmitter<void>();
  @Output() cancelled = new EventEmitter<void>();

  onConfirm(): void {
    this.confirmed.emit();
  }

  onCancel(): void {
    this.cancelled.emit();
  }
}
