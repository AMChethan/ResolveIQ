# ResolveIQ — REST API Documentation

Base URL (Local): `http://localhost:8080`  
Authentication: `Authorization: Bearer <jwt_token>` (except public routes marked **Public**).

---

## 1. Health & Auth

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Returns JSON service status & timestamp |
| `GET` | `/actuator/health` | Public | Spring Boot Actuator health probe |
| `POST` | `/api/auth/login` | Public | Authenticates email/password and returns JWT + user profile |
| `GET` | `/api/auth/me` | Authenticated | Returns current authenticated `UserResponse` |
| `POST` | `/api/auth/logout` | Authenticated | Revokes the current Bearer JWT immediately |

## 2. Users & Administration

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/users/register` | Public | Registers a new `EMPLOYEE` account (role forced to `EMPLOYEE`) |
| `GET` | `/api/users` | `ADMIN` | Lists all users |
| `GET` | `/api/users/support-engineers` | `ADMIN` | Lists active `SUPPORT_ENGINEER` users |
| `POST` | `/api/users` | `ADMIN` | Creates user with explicit role (`EMPLOYEE`, `SUPPORT_ENGINEER`, `ADMIN`) |
| `PATCH` | `/api/users/{id}/role` | `ADMIN` | Updates a user's role |
| `PATCH` | `/api/users/{id}/status` | `ADMIN` | Activates or deactivates a user account |

## 3. Dashboards & Settings

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/dashboard` | Authenticated | Returns role-specific metrics and recent tickets |
| `GET` | `/api/dashboard/employee` | Authenticated | Employee ticket metrics |
| `GET` | `/api/dashboard/engineer` | `SUPPORT_ENGINEER`, `ADMIN` | Support Engineer queue metrics |
| `GET` | `/api/dashboard/admin` | `ADMIN` | System-wide KPIs, status/priority distributions, team workloads, AI health |
| `GET` | `/api/admin/settings` | `ADMIN` | Lists configurable `system_settings` |
| `PUT` | `/api/admin/settings/{key}` | `ADMIN` | Updates a system setting |

## 4. Tickets, Comments & History

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/tickets` | Authenticated | Creates ticket (`title`, `description`, optional `priority`, `category`) and queues async AI analysis |
| `GET` | `/api/tickets` | Role-scoped | Paginated ticket list with optional `status`, `priority`, `keyword` filters |
| `GET` | `/api/tickets/search?keyword=...` | Role-scoped | Keyword search scoped by role |
| `GET` | `/api/tickets/{id}` | Owner / Assigned / `ADMIN` | Returns full `TicketResponse` |
| `PUT` | `/api/tickets/{id}` | Owner `EMPLOYEE` (open) / `ADMIN` | Updates `title`, `description`, `priority`, `category` |
| `PATCH` | `/api/tickets/{id}/status` | Assigned Engineer / `ADMIN` | Transitions status (`NEW->ASSIGNED->IN_PROGRESS->RESOLVED->CLOSED`) with optional `resolutionNotes` |
| `DELETE` | `/api/tickets/{id}` | `ADMIN` | Safely deletes ticket and child records |
| `POST` | `/api/ticket-comments` | Owner / Assigned / `ADMIN` | Adds comment as authenticated user |
| `GET` | `/api/ticket-comments/ticket/{ticketId}` | Owner / Assigned / `ADMIN` | Lists comments chronologically |
| `GET` | `/api/ticket-history/ticket/{ticketId}` | Owner / Assigned / `ADMIN` | Lists ticket audit trail |

## 5. Teams, Memberships & Assignments

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/teams` | `ADMIN`, `SUPPORT_ENGINEER` | Lists support teams |
| `POST` | `/api/teams` | `ADMIN` | Creates a team |
| `PUT` | `/api/teams/{id}` | `ADMIN` | Updates team details |
| `DELETE` | `/api/teams/{id}` | `ADMIN` | Deletes team (if no historical assignments) |
| `POST` | `/api/team-memberships` | `ADMIN` | Adds a `SUPPORT_ENGINEER` to a team with `skills` and `maxWorkload` |
| `PATCH` | `/api/team-memberships/{id}` | `ADMIN` | Updates skills or `maxWorkload` |
| `DELETE` | `/api/team-memberships/{id}` | `ADMIN` | Removes engineer from team |
| `GET` | `/api/team-memberships/team/{teamId}` | `ADMIN`, `SUPPORT_ENGINEER` | Lists members of a team |
| `GET` | `/api/team-memberships/user/{userId}` | Self or `ADMIN` | Lists teams for a user |
| `POST` | `/api/ticket-assignments` | `ADMIN` | Assigns/reassigns ticket to engineer & team |
| `GET` | `/api/ticket-assignments/ticket/{ticketId}` | Owner / Assigned / `ADMIN` | Lists ticket assignment history |
| `GET` | `/api/assignments/smart-recommendations/{ticketId}` | `ADMIN` | Ranked engineer recommendations |

## 6. Knowledge Base, RAG & AI Intelligence

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/knowledge` | Authenticated | Lists all KB articles |
| `GET` | `/api/knowledge/{id}` | Authenticated | Gets single KB article |
| `GET` | `/api/knowledge/search?keyword=...` | Authenticated | Keyword search on KB articles |
| `POST` | `/api/knowledge` | `ADMIN` | Creates KB article and generates embedding (graceful if AI offline) |
| `PUT` | `/api/knowledge/{id}` | `ADMIN` | Updates KB article and refreshes embedding |
| `DELETE` | `/api/knowledge/{id}` | `ADMIN` | Deletes KB article and its embedding |
| `POST` | `/api/knowledge/reindex` | `ADMIN` | Regenerates embeddings for all KB articles |
| `GET` | `/api/rag/search?query=...` | Authenticated | Vector/keyword KB search returning `KnowledgeDocumentResponse` |
| `POST` | `/api/rag/ask` | Authenticated | Answers question using RAG; returns `answer`, `sources`, `aiAvailable`, `fallbackReason` |
| `POST` | `/api/ai/analyze` | `ADMIN`, `SUPPORT_ENGINEER` | Ad-hoc ticket text analysis |
| `POST` | `/api/ai/tickets/{ticketId}/analyze` | Owner / Assigned / `ADMIN` | Runs & persists AI analysis |
| `POST` | `/api/ai/tickets/{ticketId}/retry` | Owner / Assigned / `ADMIN` | Retries failed/pending AI analysis (`retryCount` incremented) |
| `GET` | `/api/ai/tickets/{ticketId}/analysis` | Owner / Assigned / `ADMIN` | Returns saved `AiAnalysisResponse` |
| `GET` | `/api/ai/tickets/{ticketId}/similar` | Owner (own) / Assigned / `ADMIN` | Returns similar tickets & advisory duplicate flags |
| `GET` | `/api/ai/embedding-test` | `ADMIN` | Diagnostic embedding connectivity probe |
