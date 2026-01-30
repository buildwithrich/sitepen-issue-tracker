import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { ApiService } from '../../core/api.service';
import { NotificationService } from '../../core/notification.service';
import { Project } from '../../shared/models';

@Component({
  selector: 'app-projects',
  standalone: true,
  imports: [NgFor, NgIf, RouterLink, ReactiveFormsModule, AsyncPipe],
  template: `
    <section class="page">
      <div class="page-header">
        <div>
          <h1>Projects</h1>
          <p class="muted">Pick a project to track issues and activity.</p>
        </div>
        <form [formGroup]="form" (ngSubmit)="createProject()" class="inline-form">
          <input type="text" formControlName="name" placeholder="New project name" />
          <button type="submit" [disabled]="form.invalid">Create</button>
        </form>
      </div>

      <div class="grid">
        <article class="card" *ngFor="let project of projects">
          <h3>{{ project.name }}</h3>
          <p class="muted">Owner: {{ project.owner.displayName }}</p>
          <a [routerLink]="['/projects', project.id]">Open project</a>
        </article>
      </div>
    </section>
  `
})
export class ProjectsComponent implements OnInit {
  private fb = inject(FormBuilder);
  projects: Project[] = [];
  form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(255)]]
  });

  constructor(private api: ApiService, private notifications: NotificationService) {}

  ngOnInit(): void {
    this.loadProjects();
  }

  loadProjects(): void {
    this.api.listProjects().subscribe({
      next: (projects) => (this.projects = projects),
      error: (error) => this.notifications.error('Failed to load projects', error)
    });
  }

  createProject(): void {
    const name = this.form.value.name;
    if (!name) {
      return;
    }
    this.api.createProject(name).subscribe({
      next: (project) => {
        this.projects = [project, ...this.projects];
        this.form.reset();
        this.notifications.success('Project created', `"${project.name}" is ready.`);
      },
      error: (error) => this.notifications.error('Failed to create project', error)
    });
  }
}
