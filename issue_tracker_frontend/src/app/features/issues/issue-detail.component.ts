import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { DatePipe, NgFor, NgIf } from '@angular/common';
import { ApiService } from '../../core/api.service';
import { NotificationService } from '../../core/notification.service';
import { IssueDetail, User } from '../../shared/models';
import { WebsocketService } from '../../core/websocket.service';
import { StompSubscription } from '@stomp/stompjs';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';

@Component({
  selector: 'app-issue-detail',
  standalone: true,
  imports: [NgIf, NgFor, DatePipe, RouterLink, ReactiveFormsModule, ConfirmDialogComponent],
  template: `
    <section class="page" *ngIf="issue">
      <div class="page-header">
        <div>
          <h1>{{ issue.title }}</h1>
          <p class="muted">{{ issue.status }} · {{ issue.priority }}</p>
        </div>
        <div class="inline-form">
          <button class="ghost" (click)="openDeleteModal()">Delete issue</button>
          <a class="ghost" [routerLink]="['/projects', issue.projectId]">Back to project</a>
        </div>
      </div>

      <div class="split">
        <div class="card">
          <h2>Edit issue</h2>
          <form [formGroup]="issueForm" (ngSubmit)="save()" class="stack">
            <label>Title
              <input type="text" formControlName="title" />
            </label>
            <label>Description
              <textarea formControlName="description" rows="4"></textarea>
            </label>
            <label>Status
              <select formControlName="status">
                <option value="OPEN">Open</option>
                <option value="IN_PROGRESS">In progress</option>
                <option value="CLOSED">Closed</option>
              </select>
            </label>
            <label>Priority
              <select formControlName="priority">
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
              </select>
            </label>
            <label>Assignee
              <select formControlName="assigneeId">
                <option value="">Unassigned</option>
                <option *ngFor="let user of users" [value]="user.id">{{ user.displayName }}</option>
              </select>
            </label>
            <label>Tags (comma separated)
              <input type="text" formControlName="tags" />
            </label>
            <button type="submit">Save</button>
          </form>
        </div>

        <div class="card">
          <h2>Comments</h2>
          <div class="comment-list">
            <div class="comment" *ngFor="let comment of issue.comments">
              <p>{{ comment.body }}</p>
              <span class="muted">{{ comment.author.displayName }} · {{ comment.createdAt | date:'short' }}</span>
            </div>
          </div>
          <form [formGroup]="commentForm" (ngSubmit)="addComment()" class="inline-form">
            <input type="text" formControlName="body" placeholder="Write a comment" />
            <button type="submit">Post</button>
          </form>
        </div>
      </div>

      <div class="card">
        <h2>Activity log</h2>
        <div class="activity" *ngFor="let activity of issue.activities">
          <strong>{{ activity.actor.displayName }}</strong>
          <span>{{ activity.detail }}</span>
          <span class="muted">{{ activity.createdAt | date:'short' }}</span>
        </div>
      </div>
    </section>

    <app-confirm-dialog
      [open]="isDeleteModalOpen"
      title="Delete issue"
      message="This issue and its activity history will be removed."
      confirmLabel="Delete"
      (confirmed)="confirmDeleteIssue()"
      (cancelled)="closeDeleteModal()"
    ></app-confirm-dialog>
  `
})
export class IssueDetailComponent implements OnInit, OnDestroy {
  private fb = inject(FormBuilder);
  issue: IssueDetail | null = null;
  users: User[] = [];
  private issueId = 0;
  private subscription: StompSubscription | null = null;
  isDeleteModalOpen = false;

  issueForm = this.fb.group({
    title: [''],
    description: [''],
    status: ['OPEN'],
    priority: ['MEDIUM'],
    assigneeId: [''],
    tags: ['']
  });

  commentForm = this.fb.group({
    body: ['']
  });

  constructor(
    private route: ActivatedRoute,
    private api: ApiService,
    private websocket: WebsocketService,
    private router: Router,
    private notifications: NotificationService
  ) {}

  ngOnInit(): void {
    this.issueId = Number(this.route.snapshot.paramMap.get('id'));
    this.loadIssue();
    this.loadUsers();
    this.websocket.connect();
    this.subscription = this.websocket.subscribe(`/topic/issues/${this.issueId}`, (message) => {
      this.issue = JSON.parse(message.body) as IssueDetail;
      this.patchForm();
    });
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
  }

  loadIssue(): void {
    this.api.getIssue(this.issueId).subscribe({
      next: (issue) => {
        this.issue = issue;
        this.patchForm();
      },
      error: (error) => this.notifications.error('Failed to load issue', error)
    });
  }

  loadUsers(): void {
    this.api.listUsers().subscribe({
      next: (users) => (this.users = users),
      error: (error) => this.notifications.error('Failed to load users', error)
    });
  }

  patchForm(): void {
    if (!this.issue) {
      return;
    }
    this.issueForm.patchValue({
      title: this.issue.title,
      description: this.issue.description,
      status: this.issue.status,
      priority: this.issue.priority,
      assigneeId: this.issue.assignee ? String(this.issue.assignee.id) : '',
      tags: this.issue.tags.join(', ')
    });
  }

  save(): void {
    if (!this.issue) {
      return;
    }
    const payload = {
      ...this.issueForm.value,
      assigneeId: this.issueForm.value.assigneeId ? Number(this.issueForm.value.assigneeId) : null,
      tags: this.issueForm.value.tags
        ? String(this.issueForm.value.tags)
            .split(',')
            .map((tag) => tag.trim())
            .filter(Boolean)
        : []
    };

    this.api.updateIssue(this.issue.id, payload).subscribe({
      next: (issue) => (this.issue = issue),
      error: (error) => this.notifications.error('Failed to update issue', error)
    });
  }

  addComment(): void {
    if (!this.issue) {
      return;
    }
    const body = this.commentForm.value.body;
    if (!body) {
      return;
    }
    this.api.addComment(this.issue.id, body).subscribe({
      next: (issue) => {
        this.issue = issue;
        this.commentForm.reset();
        this.notifications.success('Comment added', 'Your comment was posted.');
      },
      error: (error) => this.notifications.error('Failed to add comment', error)
    });
  }

  openDeleteModal(): void {
    this.isDeleteModalOpen = true;
  }

  closeDeleteModal(): void {
    this.isDeleteModalOpen = false;
  }

  confirmDeleteIssue(): void {
    if (!this.issue) {
      return;
    }
    this.isDeleteModalOpen = false;
    const projectId = this.issue.projectId;
    this.api.deleteIssue(this.issue.id).subscribe({
      next: () => {
        this.notifications.success('Issue deleted', 'The issue was removed.');
        this.router.navigate(['/projects', projectId]);
      },
      error: (error) => this.notifications.error('Failed to delete issue', error)
    });
  }
}
