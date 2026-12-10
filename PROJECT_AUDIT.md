# ResolveIQ — Project Audit Report

**Audit Date:** 2026-12-07  
**Workspace:** `c:\Users\NBT\Projects\ResolveIQ`  
**Stack:** Java 17 · Spring Boot 4.2.0 · Spring Security (JWT) · Spring Data JPA / Hibernate · PostgreSQL · Spring AI 2.1.0 (Ollama) · React 19 + Vite 8

---

## 1. Existing Architecture

The repository contains two active subprojects alongside empty placeholder directories (`ai-resources/`, `backend/`, `database/schema/`, `database/seed/`, `documentation/`, `frontend/`):

- **Backend (`resolveiq/`)**: Modular monolith organized under `com.resolveiq`:
  - `config/SecurityConfig`: Stateless JWT filter chain, CORS, BCrypt `PasswordEncoder`.
  - `security/JwtAuthenticationFilter`: Extracts `Bearer` token, loads `User`, sets `ROLE_<role>` authority.
  - `controller/` (14 controllers): `AuthController`, `UserController`, `TicketController`, `TicketAssignmentController`, `TicketCommentController`, `TicketHistoryController`, `TeamController`, `TeamMembershipController`, `KnowledgeDocumentController`, `RagController`, `AiTicketController`, `SmartAssignmentController`, `EmbeddingTestController`, `HealthController`.
  - `service/` (15 services), `repository/` (10 JPA repositories), `entity/` (10 JPA entities), `dto/` (21 DTOs), `enums/TicketStatus`, `exception/GlobalExceptionHandler`, `exception/TicketNotFoundException`.
- **Frontend (`resolveiq-frontend/`)**: React 19 + Vite 8 SPA with `oxlint`. No router or centralized API client; all UI resides in a single 707-line `src/App.jsx`.
- **Version Control**: No `.git` repository initialized yet.

---

## 2. Module-by-Module Status

### Fully / Mostly Implemented (Backend)
- **Authentication & Registration** (`AuthController`, `UserController`, `AuthService`, `UserService`, `JwtService`):
  - `POST /api/auth/login` verifies BCrypt password and returns JWT + user profile.
  - `POST /api/users/register` enforces `EMPLOYEE` role and rejects duplicate emails.
- **Core Ticket Lifecycle** (`TicketController`, `TicketService`, `TicketHistoryService`):
  - Role-scoped listing/search (`ADMIN` all, `EMPLOYEE` own, `SUPPORT_ENGINEER` latest-assigned).
  - Strict status transition state machine (`NEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED`).
  - Automatic audit entries in `ticket_history`.
- **Ticket Assignment & Smart Recommendations** (`TicketAssignmentController`, `SmartAssignmentController`):
  - Admin-only ticket assignment validating `SUPPORT_ENGINEER` role and `TeamMembership`, auto-moving `NEW -> ASSIGNED`.
  - Heuristic scoring (40% team relevance, 35% skill match, 25% workload capacity).
- **Knowledge Base & RAG Core** (`KnowledgeDocumentController`, `KnowledgeEmbeddingService`, `RagSearchService`, `RagAnswerService`):
  - Document storage, Ollama embedding generation, in-memory cosine similarity top-5 search, grounded prompt answering.

### Partially Implemented / Missing Backend Functionality
- No `GET /api/auth/me`, logout/token revocation, or Admin user management endpoints (list users, create `SUPPORT_ENGINEER`/`ADMIN`, update role/active status).
- `Ticket` and `TicketResponse` lack `priority`, `category`, `resolutionNotes`, `updatedAt`, `resolvedAt`, creator metadata, and current assignee/team metadata.
- No dashboard statistics endpoints (Employee, Support Engineer, Admin) or system settings.
- `TeamController` / `TeamMembershipController` lack update/delete team, remove member, and workload limit updates.
- `KnowledgeDocumentController` lacks update (`PUT`) and pagination.
- `AiTicketAnalysisService` runs synchronously inside `afterCommit()` during ticket creation, has no failure-status/retry tracking, and lacks similar-ticket & duplicate detection.
- `RagAskResponse` does not include source citations/references.

---

## 3. Missing Frontend Integrations (`resolveiq-frontend/src/App.jsx`)

- **Implemented**: Basic Login, Register, and single-turn AI Assistant (`POST /api/rag/ask`).
- **Hardcoded / Placeholder**:
  - `Dashboard` displays hardcoded static cards (`"Ready"`, `"Enabled"`) instead of backend data.
  - `My Tickets`, `Create Ticket`, `Knowledge Base`, and `Teams` render placeholder notices.
- **Missing**:
  - Centralized API client (`VITE_API_URL`, JWT header injection, global `401`/`403` handling).
  - Role-aware routing & sidebar profile (`App.jsx` shows `"Logged In"` / `"ResolveIQ User"`).
  - Ticket Details page (comments, history, AI analysis, status transitions, resolution notes), Support Engineer Dashboard, Admin Dashboard, User Management, Team Management, and Ticket Assignment UI.

---

## 4. Backend, Database, AI & Security Findings

### Critical Security Risks
1. **Broken Access Control on 8 Controllers**: `SecurityConfig` lacks `@EnableMethodSecurity` and only enforces `.anyRequest().authenticated()`. Any authenticated `EMPLOYEE` can currently:
   - Post comments impersonating any `userId` (`CreateCommentRequest.userId`) and read comments on any ticket (`TicketCommentController`).
   - Read audit history for any ticket (`TicketHistoryController`).
   - Create/delete KB articles (`KnowledgeDocumentController`).
   - Create teams and add members (`TeamController`, `TeamMembershipController`).
   - Trigger/read AI ticket analysis (`AiTicketController`), view smart assignment workloads (`SmartAssignmentController`), and hit `/api/ai/embedding-test`.
2. **Hardcoded Secrets & Excessive Logging** in `application.properties`: plaintext database password, hardcoded JWT secret, and `logging.level.org.springframework.security=TRACE`.
3. **Hardcoded CORS**: `http://localhost:5173` in `SecurityConfig`.
4. **Missing Role Validation in `TeamMembershipService.addMember`**: Does not enforce that added users have `SUPPORT_ENGINEER` role.

### Backend Bugs
- `UpdateTicketRequest` and `UpdateTicketStatusRequest` require `@NotNull Long userId` even though `TicketController` derives the actor from `Authentication`.
- `GlobalExceptionHandler` maps all `IllegalArgumentException` to `409 Conflict` and does not handle `RuntimeException` from `AiTicketAnalysisService` (returns HTTP 500 instead of 404).
- `TicketService.deleteTicket` fails with FK violations when child rows (`ticket_history`, `ticket_comments`, `ticket_assignments`, `ai_analyses`) exist.
- `TicketService.canEditTicket` permits `SUPPORT_ENGINEER` to overwrite ticket title/description.
- `KnowledgeDocumentService.delete` leaves orphaned rows in `knowledge_embeddings`, and `create` couples embedding generation inside `@Transactional` (causing KB creation to fail when Ollama is down).

### Database Issues
- `spring.jpa.hibernate.ddl-auto=update` without Flyway/Liquibase migrations.
- Missing FK on `knowledge_embeddings.knowledge_document_id` and missing indexes on foreign keys / status columns.

### AI Issues
- Local-only Ollama (`http://localhost:11434`) with no cloud-compatible configuration or graceful fallback when Ollama is unreachable.
- `RagSearchService` applies no similarity threshold and triggers N+1 queries; `RagController.search` exposes raw entities.
- `AiTicketAnalysisService.extractField` breaks on markdown-formatted LLM output; no async processing, failure status, or retry support; no similar-ticket or duplicate detection.

---

## 5. Initial Build & Test Baseline (Pre-Fix)

| Target | Command | Result |
| :--- | :--- | :--- |
| Frontend Lint | `npm run lint` (`oxlint`) | **PASSED** (0 warnings, 0 errors) |
| Frontend Build | `npm run build` (`vite build`) | **PASSED** (built in 347 ms) |
| Frontend Tests | — | **NONE** |
| Backend Tests | `.\mvnw.cmd test -o "-Daether.syncContext.named.factory=noop"` | **FAILED (1 error)**: compiled cleanly, but `ResolveiqApplicationTests.contextLoads` failed with `JDBCConnectionException` (no test profile/H2; PostgreSQL unreachable) |

---

## 6. Prioritized Implementation Plan

1. **Phase 2 (Backend Hardening & Feature Completion)**: Enforce role/ownership security across all controllers/services, fix DTO contracts and exception handling, add priority/category/resolutionNotes, dashboard metrics, user/team management, and ticket delete cleanup.
2. **Phase 3 (Database & Security Verification)**: Add Flyway migrations (baseline-safe) + indexes + schema/seed SQL docs, externalize secrets via env vars, add `application-test.properties` (H2) + `application-prod.properties`.
3. **Phase 4 (Frontend SaaS UI)**: Build centralized API client, `react-router-dom` routing, corporate navy/blue SaaS UI across all 13 pages with loading/empty/error states and confirmation modals.
4. **Phase 5 (AI & RAG Completion)**: Async AI ticket analysis with failure status and retry, RAG citations + threshold + fallback, similar-ticket & duplicate detection, and externalized AI provider configuration.
5. **Phase 6–10 (Testing, Hardening, Docs, Git & Deployment)**: Comprehensive backend (`MockMvc` + service + repo) and frontend (`Vitest` + RTL) tests, complete documentation suite, `.env.example`, and Render/Vercel/Neon deployment setup.
