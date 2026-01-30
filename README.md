# Issue Tracker MVP

## Stack
- Backend: Spring Boot 4 (Java 17), Spring Security, JPA/Hibernate, Flyway, WebSocket (STOMP)
- Frontend: Angular 20 (standalone components), RxJS, STOMP over SockJS
- Database: PostgreSQL 16

## Quick start (local, no Docker)
1. Start Postgres and create DB `issue_tracker` with user/password `issue_tracker`.
2. Backend:
   ```bash
   cd issue_tracker_backend
   ./mvnw spring-boot:run
   ```
3. Frontend:
   ```bash
   cd issue_tracker_frontend
   npm install
   npm start
   ```
4. Visit http://localhost:4200

## Quick start (Docker Compose)
```bash
docker compose up --build
```
- Frontend: http://localhost:4200
- API: http://localhost:8081 (exposed from container 8080)

## Seed data
- Admin: `admin@issue.local` / `password123`
- User: `user@issue.local` / `password123`

Seeded on first run via `DataInitializer` in the backend.

## API highlights
- Auth: `POST /api/auth/signup`, `POST /api/auth/login`
- Projects: `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{id}`
- Issues: `GET /api/projects/{id}/issues` (pagination + filters), `POST /api/projects/{id}/issues`
- Issue detail: `GET/PUT/DELETE /api/issues/{id}`
- Comments: `POST /api/issues/{id}/comments`
- Users: `GET /api/users`
- WebSocket: `/ws` → topics `/topic/projects/{projectId}/issues` and `/topic/issues/{issueId}`

## Data model choice
Relational schema with Postgres. Projects, issues, users, comments, activities, and tags map cleanly to tables with indexes on issue status, priority, assignee, project, and lower(title) to support server-side filtering and search. Tags use an `issue_tags` join table for simple filtering and indexing.

## Quality gates
- Unit tests: Auth, Project, Issue, JWT, UserPrincipal, CurrentUserProvider services.
- Integration test: `ApiIntegrationTest` runs login + create project with H2 + Flyway.

## Trade-offs
- Authorization is rule-based (admin, project owner, reporter/assignee) without project membership.
- Activity details are simple text messages instead of structured diffs.
- WebSocket subscriptions are not authenticated.
- Frontend list sorting is server-driven and limited to allowed fields.

## If I had 2 more days
- Add project membership and role scopes (owner, maintainer, viewer).
- Expand UI (assignee picker, tag chips, richer activity formatting).
- Add optimistic UI updates with retry strategies.
- Add audit logging and more granular permissions tests.
- Container health checks and CI pipeline.
