export interface User {
  id: number;
  email: string;
  displayName: string;
  role: 'USER' | 'ADMIN';
}

export interface Project {
  id: number;
  name: string;
  owner: User;
  createdAt: string;
}

export type IssueStatus = 'OPEN' | 'IN_PROGRESS' | 'CLOSED';
export type IssuePriority = 'LOW' | 'MEDIUM' | 'HIGH';

export interface Issue {
  id: number;
  projectId: number;
  title: string;
  status: IssueStatus;
  priority: IssuePriority;
  assignee?: User | null;
  reporter: User;
  tags: string[];
  createdAt: string;
  updatedAt: string;
}

export interface Comment {
  id: number;
  author: User;
  body: string;
  createdAt: string;
}

export interface Activity {
  id: number;
  actor: User;
  type: string;
  detail: string;
  createdAt: string;
}

export interface IssueDetail extends Issue {
  description: string;
  comments: Comment[];
  activities: Activity[];
}

export interface PageResponse<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface AuthResponse {
  token: string;
  user: User;
}
