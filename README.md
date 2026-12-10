# ResolveIQ — AI-Powered Enterprise IT Support & Ticket Management Platform

ResolveIQ is a full-stack enterprise IT service management (ITSM) platform built with **Java 17, Spring Boot 4.2, Spring Security (JWT), PostgreSQL, Flyway, Spring AI (Ollama), and React 19 + Vite**. It combines strict role-based ticket lifecycle management with asynchronous AI ticket triage, Smart Engineer Assignment, and Retrieval-Augmented Generation (RAG) over an enterprise knowledge base.

---

## Key Features

- **Stateless JWT Authentication & Server-Side Logout Revocation**: BCrypt password hashing, `JwtAuthenticationFilter`, token blocklist on `POST /api/auth/logout`, and strict `401` / `403` JSON error handling.
- **Role-Based Access Control (RBAC)**:
  - **EMPLOYEE**: Self-registration (strictly `EMPLOYEE` only), create/edit/search/track own tickets, add comments, query RAG AI Assistant, browse Knowledge Base.
  - **SUPPORT_ENGINEER**: Dedicated Engineer Workbench for assigned tickets, status transitions (`ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED`), resolution notes, AI triage insights, and similar-ticket detection.
  - **ADMIN**: Organization-wide metrics dashboard, user provisioning & role/status management, team & skill capacity management, Smart Assignment engine, Knowledge Base CRUD & reindexing, and system settings.
- **Fault-Tolerant Asynchronous AI Ticket Intelligence**:
  - Tickets are committed to PostgreSQL **before** asynchronous AI triage (`@Async` after transaction commit) runs via Spring AI + Ollama.
  - If the AI service is offline, ticket creation still succeeds; `ai_analyses` records `FAILED` status with error details and supports manual retry (`POST /api/ai/tickets/{id}/retry`).
- **RAG Knowledge Assistant with Graceful Fallback**:
  - Generates vector embeddings (`nomic-embed-text`), performs thresholded cosine similarity search, cites matched KB sources, and degrades gracefully to keyword-matched KB excerpts if the chat model is unavailable.
- **Advisory Similar & Duplicate Ticket Detection**:
  - Surfaces related tickets and high-overlap duplicate warnings without auto-closing or overriding human review.

---

## Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Frontend** | React 19, JavaScript, Vite 8, React Router 7, Responsive CSS, Vitest + React Testing Library, Oxlint |
| **Backend** | Java 17, Spring Boot 4.2.0, Spring Security, JJWT 0.12.6, Spring Data JPA, Hibernate, Spring Actuator |
| **Database** | PostgreSQL, Flyway (`V1`, `V2`), H2 (isolated test profile) |
| **AI / RAG** | Spring AI 2.1.0, Ollama (`llama3.2` chat + `nomic-embed-text` embeddings) |

---

## Local Setup & Execution

### 1. Prerequisites
- **Java 17+**
- **Node.js 20+** and **npm**
- **PostgreSQL 15+** (database `resolveiq`)
- **Ollama** (optional for local AI; application degrades gracefully when offline):
  ```bash
  ollama pull llama3.2
  ollama pull nomic-embed-text
  ```

### 2. Environment Configuration
Copy `.env.example` to `.env` (or export variables in your shell) and update database credentials and `JWT_SECRET`.

### 3. Run the Backend (`resolveiq/`)
```powershell
cd resolveiq
.\mvnw.cmd spring-boot:run
```
Flyway automatically applies `V1__baseline_schema.sql` and `V2__hardening_columns_indexes_and_settings.sql` on startup (`baseline-on-migrate=true` preserves any existing tables).  
Optional sample teams, KB articles, and settings are in [database/seed/01_seed.sql](database/seed/01_seed.sql).

### 4. Run the Frontend (`resolveiq-frontend/`)
```powershell
cd resolveiq-frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## Running Tests

### Backend (13 tests — isolated H2 profile, zero external DB/Ollama required)
```powershell
cd resolveiq
.\mvnw.cmd test
```

### Frontend (Vitest + Oxlint + Vite Production Build)
```powershell
cd resolveiq-frontend
npm test
npm run lint
npm run build
```

---

## Documentation Index

- [PROJECT_AUDIT.md](PROJECT_AUDIT.md) — Initial codebase audit and resolved findings
- [ARCHITECTURE.md](ARCHITECTURE.md) — System architecture, security model, and async AI/RAG pipeline
- [DATABASE_DESIGN.md](DATABASE_DESIGN.md) — Schema, relationships, indexes, and Flyway strategy
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — REST endpoints, permissions, and payloads
- [TESTING_GUIDE.md](TESTING_GUIDE.md) — Automated test suites and manual workflow verification
- [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) — Production deployment on Vercel, Render, Neon, and cloud AI
