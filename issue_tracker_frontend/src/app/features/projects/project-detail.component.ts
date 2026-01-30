import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { NgFor, NgIf } from '@angular/common';
import { ApiService } from '../../core/api.service';
import { NotificationService } from '../../core/notification.service';
import { Issue, Project, User } from '../../shared/models';
import { WebsocketService } from '../../core/websocket.service';
import { StompSubscription } from '@stomp/stompjs';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';

@Component({
  selector: 'app-project-detail',
  standalone: true,
  imports: [NgIf, NgFor, RouterLink, ReactiveFormsModule, ConfirmDialogComponent],
  template: `
    <section class="page" *ngIf="project">
      <div class="page-header">
        <div>
          <h1>{{ project.name }}</h1>
          <p class="muted">Owner: {{ project.owner.displayName }}</p>
        </div>
        <div class="inline-form">
          <button class="ghost" (click)="openDeleteModal()">Delete project</button>
          <button class="ghost" routerLink="/projects">Back to projects</button>
        </div>
      </div>

      <div class="filters">
        <form [formGroup]="filterForm" (ngSubmit)="applyFilters()" class="filter-grid">
          <input type="text" placeholder="Search title" formControlName="q" />
          <select formControlName="status">
            <option value="">All status</option>
            <option value="OPEN">Open</option>
            <option value="IN_PROGRESS">In progress</option>
            <option value="CLOSED">Closed</option>
          </select>
          <select formControlName="priority">
            <option value="">All priority</option>
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </select>
          <select formControlName="assigneeId">
            <option value="">All assignees</option>
            <option *ngFor="let user of users" [value]="user.id">{{ user.displayName }}</option>
          </select>
          <input type="text" placeholder="Tag" formControlName="tag" />
          <select formControlName="sortBy">
            <option value="updatedAt">Sort by updated</option>
            <option value="createdAt">Sort by created</option>
            <option value="priority">Sort by priority</option>
            <option value="status">Sort by status</option>
            <option value="title">Sort by title</option>
          </select>
          <select formControlName="sortDir">
            <option value="desc">Descending</option>
            <option value="asc">Ascending</option>
          </select>
          <button type="submit">Filter</button>
        </form>
      </div>

      <div class="split">
        <div class="card">
          <h2>Issues</h2>
          <div class="issue-list">
            <a *ngFor="let issue of issues" [routerLink]="['/issues', issue.id]" class="issue-row">
              <div>
                <h4>{{ issue.title }}</h4>
                <p class="muted">{{ issue.status }} · {{ issue.priority }}</p>
              </div>
              <span class="pill">{{ issue.assignee?.displayName || 'Unassigned' }}</span>
            </a>
          </div>
          <div class="inline-form">
            <button class="ghost" (click)="prevPage()" [disabled]="page <= 0">Prev</button>
            <span class="muted">Page {{ page + 1 }} of {{ totalPages }}</span>
            <button class="ghost" (click)="nextPage()" [disabled]="page + 1 >= totalPages">Next</button>
            <select [value]="size" (change)="changeSize($any($event.target).value)">
              <option value="5">5</option>
              <option value="10">10</option>
              <option value="20">20</option>
              <option value="50">50</option>
            </select>
          </div>
        </div>

        <div class="card">
          <h2>New issue</h2>
          <form [formGroup]="issueForm" (ngSubmit)="createIssue()" class="stack">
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
              <input type="text" formControlName="tags" placeholder="frontend, ux" />
            </label>
            <button type="submit">Create issue</button>
          </form>
        </div>
      </div>
    </section>

    <app-confirm-dialog
      [open]="isDeleteModalOpen"
      title="Delete project"
      message="This project and all its issues will be removed."
      confirmLabel="Delete"
      (confirmed)="confirmDeleteProject()"
      (cancelled)="closeDeleteModal()"
    ></app-confirm-dialog>
  `
})
export class ProjectDetailComponent implements OnInit, OnDestroy {
  private fb = inject(FormBuilder);
  project: Project | null = null;
  issues: Issue[] = [];
  users: User[] = [];
  private subscription: StompSubscription | null = null;
  isDeleteModalOpen = false;
  private projectId = 0;
  page = 0;
  size = 10;
  total = 0;
  totalPages = 1;

  filterForm = this.fb.group({
    q: [''],
    status: [''],
    priority: [''],
    assigneeId: [''],
    tag: [''],
    sortBy: ['updatedAt'],
    sortDir: ['desc']
  });

  issueForm = this.fb.group({
    title: [''],
    description: [''],
    status: ['OPEN'],
    priority: ['MEDIUM'],
    assigneeId: [''],
    tags: ['']
  });

  constructor(
    private route: ActivatedRoute,
    private api: ApiService,
    private websocket: WebsocketService,
    private router: Router,
    private notifications: NotificationService
  ) {}

  ngOnInit(): void {
    this.projectId = Number(this.route.snapshot.paramMap.get('id'));
    this.loadProject();
    this.loadUsers();
    this.route.queryParams.subscribe((params) => {
      this.page = Number(params['page'] ?? 0);
      this.size = Number(params['size'] ?? 10);
      this.filterForm.patchValue({
        q: params['q'] ?? '',
        status: params['status'] ?? '',
        priority: params['priority'] ?? '',
        assigneeId: params['assigneeId'] ?? '',
        tag: params['tag'] ?? '',
        sortBy: params['sortBy'] ?? 'updatedAt',
        sortDir: params['sortDir'] ?? 'desc'
      }, { emitEvent: false });
      this.loadIssues();
    });
    this.websocket.connect();
    this.subscription = this.websocket.subscribe(`/topic/projects/${this.projectId}/issues`, (message) => {
      const payload = JSON.parse(message.body) as Issue;
      const existing = this.issues.find((issue) => issue.id === payload.id);
      if (existing) {
        Object.assign(existing, payload);
      } else {
        this.issues = [payload, ...this.issues];
      }
    });
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
  }

  loadProject(): void {
    this.api.getProject(this.projectId).subscribe({
      next: (project) => (this.project = project),
      error: (error) => this.notifications.error('Failed to load project', error)
    });
  }

  loadUsers(): void {
    this.api.listUsers().subscribe({
      next: (users) => (this.users = users),
      error: (error) => this.notifications.error('Failed to load users', error)
    });
  }

  loadIssues(): void {
    const filters = {
      ...this.filterForm.value,
      page: this.page,
      size: this.size
    };
    this.api.listIssues(this.projectId, filters).subscribe({
      next: (result) => {
        this.issues = result.items;
        this.total = result.total;
        this.totalPages = Math.max(1, Math.ceil(this.total / this.size));
      },
      error: (error) => this.notifications.error('Failed to load issues', error)
    });
  }

  applyFilters(): void {
    this.page = 0;
    this.updateQueryParams();
  }

  createIssue(): void {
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

    this.api.createIssue(this.projectId, payload).subscribe({
      next: () => {
        this.issueForm.reset({ status: 'OPEN', priority: 'MEDIUM' });
        this.page = 0;
        this.updateQueryParams();
        this.notifications.success('Issue created', 'The issue was added to the project.');
      },
      error: (error) => this.notifications.error('Failed to create issue', error)
    });
  }

  prevPage(): void {
    if (this.page > 0) {
      this.page -= 1;
      this.updateQueryParams();
    }
  }

  nextPage(): void {
    if (this.page + 1 < this.totalPages) {
      this.page += 1;
      this.updateQueryParams();
    }
  }

  changeSize(value: string): void {
    this.size = Number(value);
    this.page = 0;
    this.updateQueryParams();
  }

  updateQueryParams(): void {
    const params = {
      ...this.filterForm.value,
      page: this.page,
      size: this.size
    };
    this.router.navigate([], { relativeTo: this.route, queryParams: params });
  }

  openDeleteModal(): void {
    this.isDeleteModalOpen = true;
  }

  closeDeleteModal(): void {
    this.isDeleteModalOpen = false;
  }

  confirmDeleteProject(): void {
    if (!this.project) {
      return;
    }
    this.isDeleteModalOpen = false;
    this.api.deleteProject(this.project.id).subscribe({
      next: () => {
        this.notifications.success('Project deleted', 'The project was removed.');
        this.router.navigate(['/projects']);
      },
      error: (error) => this.notifications.error('Failed to delete project', error)
    });
  }
}
