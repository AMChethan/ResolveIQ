# ResolveIQ — Testing Guide

## 1. Automated Backend Tests (Java 17 + Spring Boot + H2)

The backend test suite uses an isolated `test` profile ([application-test.properties](resolveiq/src/test/resources/application-test.properties)) running **H2 in PostgreSQL compatibility mode** with `ChatModel` and `EmbeddingModel` mocked via `@MockitoBean`. No running PostgreSQL or Ollama instance is required.

```powershell
cd resolveiq
.\mvnw.cmd test
```

### Covered Backend Suites (13 Tests)
- [ResolveiqApplicationTests.java](resolveiq/src/test/java/com/resolveiq/ResolveiqApplicationTests.java): Full Spring context load verification.
- [AuthAndSecurityIntegrationTest.java](resolveiq/src/test/java/com/resolveiq/AuthAndSecurityIntegrationTest.java):
  - Public registration role locking (`EMPLOYEE` only) & duplicate email `409`.
  - Unauthenticated `401` JSON responses & JWT revocation on `POST /api/auth/logout`.
  - Deactivated user login block (`403`).
  - Role & ownership matrix across `EMPLOYEE`, `SUPPORT_ENGINEER`, and `ADMIN` (tickets, comments, history, teams, knowledge base, smart recommendations, settings).
- [EndToEndWorkflowIntegrationTest.java](resolveiq/src/test/java/com/resolveiq/EndToEndWorkflowIntegrationTest.java):
  - **Workflow 1–3**: Employee registration/login/ticket creation -> async AI analysis -> Admin team/engineer setup -> Smart Assignment -> Engineer status progression & resolution -> Admin safe delete.
  - **Workflow 4**: KB creation -> RAG Q&A with cited sources -> graceful `aiAvailable=false` fallback when chat model fails.
  - **Workflow 5**: AI unavailable during ticket creation -> ticket commits (`201`) -> `AiAnalysis` records `FAILED` -> `POST /api/ai/tickets/{id}/retry` recovers and increments `retryCount`.
- [SmartAssignmentServiceTest.java](resolveiq/src/test/java/com/resolveiq/SmartAssignmentServiceTest.java): Scoring logic, active-engineer filtering, and heuristic fallback without AI analysis.
- [TicketRepositoryTest.java](resolveiq/src/test/java/com/resolveiq/TicketRepositoryTest.java): JPA query isolation & unassigned count.

---

## 2. Automated Frontend Tests, Lint & Build

```powershell
cd resolveiq-frontend
npm test
npm run lint
npm run build
```

### Covered Frontend Suite (5 Tests)
- [App.test.jsx](resolveiq-frontend/src/test/App.test.jsx):
  - Login form validation and authenticated redirect to Dashboard.
  - Registration password-mismatch validation and `POST /api/users/register`.
  - Route role protection (`EMPLOYEE` blocked from `/admin/users`).
  - Create Ticket validation, submission, and navigation to Ticket Details.
  - AI Assistant cited sources and offline fallback banner rendering.

---

## 3. Manual End-to-End Verification Checklist (PostgreSQL + Ollama)

1. Start PostgreSQL and Ollama (`ollama serve`).
2. Start backend (`cd resolveiq; .\mvnw.cmd spring-boot:run`) and frontend (`cd resolveiq-frontend; npm run dev`).
3. Verify `/api/health` and `/actuator/health` return `UP`.
4. Walk through all 5 core user workflows in the browser and verify `ticket_history` and `ai_analyses` tables in pgAdmin.
