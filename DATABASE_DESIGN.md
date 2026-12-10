# ResolveIQ — Database Design

## 1. Migration Strategy

ResolveIQ uses **Flyway** (`spring-boot-starter-flyway` + `flyway-database-postgresql`) with `spring.flyway.baseline-on-migrate=true` and `spring.jpa.hibernate.ddl-auto=validate`:
- [V1__baseline_schema.sql](resolveiq/src/main/resources/db/migration/V1__baseline_schema.sql): Idempotent `CREATE TABLE IF NOT EXISTS` baseline for fresh PostgreSQL / Neon deployments.
- [V2__hardening_columns_indexes_and_settings.sql](resolveiq/src/main/resources/db/migration/V2__hardening_columns_indexes_and_settings.sql): Safe `ADD COLUMN IF NOT EXISTS`, performance indexes, and default `system_settings` seed rows.
- Reference SQL scripts for pgAdmin inspection are maintained in [database/schema/01_schema.sql](database/schema/01_schema.sql) and [database/seed/01_seed.sql](database/seed/01_seed.sql).

---

## 2. Entity Relationship Summary

| Table | Purpose | Key Constraints & Relationships |
| :--- | :--- | :--- |
| `users` | Employees, Support Engineers, Admins | `email` UNIQUE NOT NULL, `role` NOT NULL, `active` NOT NULL |
| `teams` | Support engineering groups | `name` UNIQUE NOT NULL |
| `team_memberships` | Maps engineers to teams with skills & capacity | FK `user_id -> users(id)`, FK `team_id -> teams(id)`, UNIQUE `(user_id, team_id)` |
| `tickets` | Core support requests | FK `created_by -> users(id)`, `status` (`NEW`/`ASSIGNED`/`IN_PROGRESS`/`RESOLVED`/`CLOSED`), `priority` (`LOW`/`MEDIUM`/`HIGH`/`CRITICAL`) |
| `ticket_assignments` | Assignment & reassignment audit trail | FK `ticket_id -> tickets(id)`, `team_id -> teams(id)`, `assigned_to -> users(id)`, `assigned_by -> users(id)` |
| `ticket_comments` | Ticket discussion thread | FK `ticket_id -> tickets(id)`, `user_id -> users(id)` |
| `ticket_history` | Immutable lifecycle audit log | FK `ticket_id -> tickets(id)`, `performed_by -> users(id)` |
| `ai_analyses` | 1:1 AI triage result & failure/retry state | UNIQUE FK `ticket_id -> tickets(id)`, `status` (`PENDING`/`COMPLETED`/`FAILED`), `retry_count` |
| `knowledge_documents` | Enterprise KB articles & runbooks | `title`, `content (TEXT)`, `category`, `source` |
| `knowledge_embeddings` | Stored vector embeddings for KB documents | FK `knowledge_document_id -> knowledge_documents(id) ON DELETE CASCADE` |
| `system_settings` | Admin-configurable platform defaults | `setting_key` UNIQUE NOT NULL, `setting_value` |

---

## 3. Indexes

Created in `V2__hardening_columns_indexes_and_settings.sql`:
- `idx_tickets_created_by` on `tickets(created_by)`
- `idx_tickets_status` on `tickets(status)`
- `idx_tickets_priority` on `tickets(priority)`
- `idx_ticket_assignments_ticket_id` on `ticket_assignments(ticket_id)`
- `idx_ticket_assignments_assigned_to` on `ticket_assignments(assigned_to)`
- `idx_ticket_comments_ticket_id` on `ticket_comments(ticket_id)`
- `idx_ticket_history_ticket_id` on `ticket_history(ticket_id)`
- `idx_team_memberships_team_id` on `team_memberships(team_id)`
- `idx_knowledge_embeddings_doc_id` on `knowledge_embeddings(knowledge_document_id)`
