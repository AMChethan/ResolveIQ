# ResolveIQ — System Architecture

## 1. High-Level Architecture

ResolveIQ is structured as a **modular monolith** backend (`resolveiq/`) paired with a **Single Page Application** frontend (`resolveiq-frontend/`):

```
[ React 19 + Vite SPA ]
         |  HTTPS / REST + Bearer JWT
         v
[ Spring Security Filter Chain ]
  - CORS (env-configured origins)
  - JwtAuthenticationFilter + TokenRevocationService
  - @EnableMethodSecurity (@PreAuthorize)
         |
         v
[ REST Controllers (16) ] ---> [ GlobalExceptionHandler ]
         |
         v
[ Service Layer (17) ]
  - TicketService, TicketAccessService, TicketAssignmentService
  - SmartAssignmentService, DashboardService, SystemSettingService
  - AiTicketAnalysisService, AiTicketAnalysisAsyncService (@Async)
  - RagSearchService, RagAnswerService, KnowledgeDocumentService
         |                         |
         v                         v
[ Spring Data JPA + Flyway ]   [ Spring AI ChatClient & EmbeddingModel ]
         |                         |
         v                         v
[ PostgreSQL (Neon / Local) ]  [ Ollama / Hosted Model Service ]
```

---

## 2. Security & Authorization Design

- **Stateless Session**: `SessionCreationPolicy.STATELESS` with CSRF disabled (Bearer JWT in `Authorization` header, never cookies).
- **Password Security**: `BCryptPasswordEncoder` hashes all passwords on registration and admin provisioning.
- **Public Registration Guard**: `POST /api/users/register` ignores any client-supplied role and hardcodes `role = "EMPLOYEE"`.
- **Logout Revocation**: `POST /api/auth/logout` registers the JWT in `TokenRevocationService` until its expiration timestamp; `JwtAuthenticationFilter` rejects revoked tokens and deactivated (`active = false`) accounts.
- **Defense in Depth**:
  1. **Controller layer**: `@PreAuthorize("hasRole('ADMIN')")` / `@PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_ENGINEER')")`.
  2. **Service layer**: `TicketAccessService.requireViewAccess(ticketId, actor)` enforces ticket isolation (`EMPLOYEE` sees only tickets they created; `SUPPORT_ENGINEER` sees only tickets currently assigned to them; `ADMIN` sees all).
  3. **Actor derivation**: All mutating endpoints (`POST /api/tickets`, `PUT /api/tickets/{id}`, `PATCH /api/tickets/{id}/status`, `POST /api/ticket-comments`, `POST /api/ticket-assignments`) derive the acting user strictly from Spring Security's `Authentication` principal rather than trusting `userId` in the request body.

---

## 3. Asynchronous AI Pipeline & Fault Tolerance

1. **Ticket Persistence First**: `TicketService.createTicket` persists the `Ticket`, records a `TICKET_CREATED` entry in `ticket_history`, and inserts an `ai_analyses` row with `status = PENDING`.
2. **Post-Commit Async Trigger**: Using `TransactionSynchronizationManager.registerSynchronization(... afterCommit)`, `AiTicketAnalysisAsyncService.analyzeTicketAsync(ticketId)` executes on the `aiTaskExecutor` thread pool only **after** the ticket transaction has safely committed.
3. **Failure Recording & Retry**: If Ollama is unreachable or times out, `AiTicketAnalysisService` catches the error, persists `status = FAILED` and `error_message` on `ai_analyses`, and allows retry via `POST /api/ai/tickets/{ticketId}/retry` (incrementing `retry_count`).

---

## 4. RAG & Smart Assignment Design

- **RAG Retrieval**:
  - Knowledge articles (`knowledge_documents`) generate vector embeddings via `EmbeddingModel` stored in `knowledge_embeddings`.
  - `RagSearchService` computes cosine similarity against a configurable threshold (`resolveiq.rag.similarity-threshold`, default `0.25`) using batch document fetching (`findAllById`) to avoid N+1 queries.
  - If the embedding model is unavailable, `RagSearchService` falls back to keyword token scoring.
  - `RagAnswerService` uses a strict grounding system prompt and returns `RagAskResponse` with `sources` and `aiAvailable` status. If the LLM is unreachable, it returns `aiAvailable = false` alongside matched KB summaries instead of failing with HTTP 500.
- **Smart Assignment Scoring**:
  - `totalScore = (teamScore * 0.40) + (skillScore * 0.35) + (workloadScore * 0.25)`.
  - Uses completed AI category/team recommendations when available and seamlessly falls back to ticket metadata/text heuristics if AI analysis is pending or failed.
