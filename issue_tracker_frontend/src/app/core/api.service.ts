import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Issue, IssueDetail, PageResponse, Project, User } from '../shared/models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  listProjects(): Observable<Project[]> {
    return this.http.get<Project[]>('/api/projects');
  }

  getProject(id: number): Observable<Project> {
    return this.http.get<Project>(`/api/projects/${id}`);
  }

  createProject(name: string): Observable<Project> {
    return this.http.post<Project>('/api/projects', { name });
  }

  listUsers(): Observable<User[]> {
    return this.http.get<User[]>('/api/users');
  }

  listIssues(projectId: number, filters: Record<string, any>): Observable<PageResponse<Issue>> {
    let params = new HttpParams();
    Object.entries(filters).forEach(([key, value]) => {
      if (value !== null && value !== undefined && value !== '') {
        params = params.set(key, value);
      }
    });
    return this.http.get<PageResponse<Issue>>(`/api/projects/${projectId}/issues`, { params });
  }

  getIssue(id: number): Observable<IssueDetail> {
    return this.http.get<IssueDetail>(`/api/issues/${id}`);
  }

  createIssue(projectId: number, payload: any): Observable<IssueDetail> {
    return this.http.post<IssueDetail>(`/api/projects/${projectId}/issues`, payload);
  }

  updateIssue(id: number, payload: any): Observable<IssueDetail> {
    return this.http.put<IssueDetail>(`/api/issues/${id}`, payload);
  }

  addComment(id: number, body: string): Observable<IssueDetail> {
    return this.http.post<IssueDetail>(`/api/issues/${id}/comments`, { body });
  }

  deleteIssue(id: number): Observable<void> {
    return this.http.delete<void>(`/api/issues/${id}`);
  }

  deleteProject(id: number): Observable<void> {
    return this.http.delete<void>(`/api/projects/${id}`);
  }
}
