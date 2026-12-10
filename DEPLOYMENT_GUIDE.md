# ResolveIQ — Production Deployment Guide

## Recommended Cloud Architecture

- **Frontend**: **Vercel** (`resolveiq-frontend/`)
- **Backend**: **Render** Docker Web Service (`resolveiq/`)
- **Database**: **Neon PostgreSQL** (managed serverless PostgreSQL)
- **AI Provider**: **Hosted Ollama / Cloud GPU Endpoint** (reachable via HTTPS from Render; local `localhost:11434` is not reachable from cloud hosts)

---

## 1. Database Setup (Neon PostgreSQL)

1. Create a Neon project and database named `resolveiq`.
2. Copy the JDBC URL with SSL enabled:
   ```
   jdbc:postgresql://<your-neon-host>/resolveiq?sslmode=require
   ```
3. Store username and password securely for Render environment variables.
4. On first backend startup with `SPRING_PROFILES_ACTIVE=prod`, Flyway automatically runs `V1__baseline_schema.sql` and `V2__hardening_columns_indexes_and_settings.sql`, and Hibernate validates the schema (`ddl-auto=validate`).
5. Enable Neon automated point-in-time recovery / snapshots for production backups.

---

## 2. AI Service Setup (Production-Reachable)

Because Render runs in the cloud, **do not** point `OLLAMA_BASE_URL` to `http://localhost:11434`.
- Deploy Ollama on a GPU-enabled VM or managed container (with `llama3.2` and `nomic-embed-text` pulled) behind HTTPS and an authenticated reverse proxy, and set `OLLAMA_BASE_URL` on Render.
- If the AI service is temporarily unreachable, ResolveIQ remains operational: tickets save normally (`ai_analyses.status = FAILED` with retry support) and the AI Assistant falls back to Knowledge Base search results.

---

## 3. Backend Deployment (Render)

[render.yaml](render.yaml) and [resolveiq/Dockerfile](resolveiq/Dockerfile) are pre-configured.

Set these **required** environment variables in Render (never commit real values):
- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL=jdbc:postgresql://<neon-host>/resolveiq?sslmode=require`
- `DB_USERNAME=<neon-user>`
- `DB_PASSWORD=<neon-password>`
- `JWT_SECRET=<base64-encoded-256-bit-secret>` (generate with `openssl rand -base64 32`)
- `CORS_ALLOWED_ORIGINS=https://<your-vercel-app>.vercel.app`
- `OLLAMA_BASE_URL=https://<your-hosted-ollama-url>`
- `OLLAMA_CHAT_MODEL=llama3.2`
- `OLLAMA_EMBEDDING_MODEL=nomic-embed-text`

Health check path: `/actuator/health`.

---

## 4. Frontend Deployment (Vercel)

[resolveiq-frontend/vercel.json](resolveiq-frontend/vercel.json) includes SPA rewrite rules so browser refreshes on deep links (`/tickets/42`, `/admin/users`) resolve properly.

1. Import the repository in Vercel with **Root Directory** set to `resolveiq-frontend`.
2. Build Command: `npm run build` · Output Directory: `dist`.
3. Add Environment Variable:
   - `VITE_API_URL=https://<your-render-backend>.onrender.com`
4. Update `CORS_ALLOWED_ORIGINS` on Render to include your exact Vercel production domain.

---

## 5. Initial Production Bootstrap

1. Register your initial user via `/register`, or insert/promote an initial `ADMIN` account in Neon SQL Editor (remember to store a BCrypt hash—never plaintext passwords).
2. Sign in as `ADMIN`, provision `SUPPORT_ENGINEER` accounts under **User Management**, create teams under **Team Management**, and seed Knowledge Base articles under **Knowledge Base**.
