# CareerPulse AI — AI-Powered Job Finder & Resume Intelligence Platform

A full-stack, commercial-grade **AI-Powered Job Finder, Career Recommendation Engine, ATS Compatibility Analyzer, and Resume Improvement Platform** built with **Java 21 + Spring Boot 3**, **MySQL 8 + Flyway**, **React 18 + Tailwind CSS**, and configurable **OpenAI-compatible LLM + built-in Java NLP fallback**.

---

## Core Capabilities

1. **Authentication & Role-Based Security**: Registration, BCrypt hashing, JWT access & refresh tokens, email verification, forgot/reset password, and RBAC (`JOB_SEEKER` and `ADMIN`).
2. **Resume Upload & AI Resume Parser**: Supports `PDF`, `DOCX`, and `DOC` uploads with signature/size validation, Apache PDFBox & POI extraction, structured parsing into SQL, review/edit workflow, profile syncing, and resume version history.
3. **AI-Powered Job Recommendation Engine**: Weighted compatibility scoring (0–100) across technical skills, role/resume relevance, work experience, education, and career preferences, with transparent matched/missing skill breakdowns and improvement tips.
4. **Resume ATS Compatibility Checker + PDF Export**: Evaluates skills, keywords, experience, education, section completeness, contact validity, and formatting against any job description, includes an explicit estimated-score disclaimer, and exports styled PDF reports.
5. **Grounded AI Resume Improvement Assistant**: Rewrites summaries, work bullets, project descriptions, and career objectives strictly from user-provided facts (zero fabrication of credentials or metrics) with human-in-the-loop review before saving.
6. **Job Search, External Feed Integration & Application Tracker**: Multi-criteria search/sorting, bookmarks (`saved_jobs`), full application lifecycle (`SAVED` → `APPLIED` → `UNDER_REVIEW` → `INTERVIEW_SCHEDULED` → `SELECTED`/`REJECTED`), interview dates, notes, and scheduled reminders.
7. **Admin Console & Monitoring**: Platform analytics, user management, job & company CRUD, external job feed synchronization, reported job moderation, AI usage/token monitoring, and runtime settings.

---

## Project Structure

- [ARCHITECTURE.md](file:///c:/Users/anike/OneDrive/Desktop/JavaProject/docs/ARCHITECTURE.md) — Modular system architecture & AI fallback design
- [ER_DIAGRAM.md](file:///c:/Users/anike/OneDrive/Desktop/JavaProject/docs/ER_DIAGRAM.md) — Entity-Relationship diagram & 27-table inventory
- [V1__initial_schema.sql](file:///c:/Users/anike/OneDrive/Desktop/JavaProject/backend/src/main/resources/db/migration/V1__initial_schema.sql) — Flyway MySQL 8 DDL schema
- [V2__seed_reference_data.sql](file:///c:/Users/anike/OneDrive/Desktop/JavaProject/backend/src/main/resources/db/migration/V2__seed_reference_data.sql) — Reference skills, categories & default settings
- [CareerPulseAI.postman_collection.json](file:///c:/Users/anike/OneDrive/Desktop/JavaProject/docs/CareerPulseAI.postman_collection.json) — Postman API test collection
- `backend/` — Spring Boot 3 REST API, JPA entities, security, AI/NLP, ATS, PDF export, and JUnit 5/Mockito/Integration tests
- `frontend/` — React 18 + Vite + Tailwind CSS SaaS interface with light/dark mode and Recharts analytics

---

## Prerequisites

- **Java 21+** (JDK 21 LTS or newer)
- **Maven 3.9+** (or IntelliJ IDEA bundled Maven)
- **MySQL 8.0** (for local/production runtime)
- **Node.js 20+** and **npm** (for frontend development)
- *(Optional)* **Docker & Docker Compose**

---

## Environment Configuration

Copy `.env.example` to `.env` and customize values:

```bash
cp .env.example .env
```

### Configuring Optional AI / External APIs
- **OpenAI-Compatible LLM**: Set `OPENAI_API_KEY` (and optionally `OPENAI_BASE_URL` / `OPENAI_MODEL`). If `OPENAI_API_KEY` is blank or unreachable, `AiOrchestrationService` automatically falls back to the built-in deterministic **Java NLP & Skill-Taxonomy Engine** (`NlpHeuristicEngine`).
- **External Job Feeds**: Set `EXTERNAL_JOBS_ENABLED=true` and `EXTERNAL_JOBS_API_URL` (defaults to Arbeitnow public feed) or trigger sync from **Admin Console → Manage Jobs → Sync External Feed**.
- **SMTP Email**: Set `MAIL_ENABLED=true` with `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`.

---

## Running Locally

### 1. Database Setup (MySQL 8)
Create the database (or let `createDatabaseIfNotExist=true` create it automatically):
```sql
CREATE DATABASE IF NOT EXISTS careerpulse_ai CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Flyway automatically applies `V1__initial_schema.sql` and `V2__seed_reference_data.sql` on startup.

### 2. Backend (Spring Boot)
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
- API Base URL: `http://localhost:8080/api`
- Swagger UI / OpenAPI Docs: `http://localhost:8080/swagger-ui.html`

### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
- Web App URL: `http://localhost:5173`

### Default Local Evaluation Accounts
When `APP_SEED_DEMO_USERS=true` (default in local dev):
- **Demo Job Seeker**: `alex.morgan@careerpulse.ai` / `Seeker@12345`
- **Demo Admin**: `admin@careerpulse.ai` / `Admin@12345`

*(Note: Seeded sample job listings are transparently labeled `Sample Demo` in the UI and database.)*

---

## Running with Docker Compose

```bash
docker compose up --build -d
```
- Frontend: `http://localhost`
- Backend API & Swagger: `http://localhost:8080/swagger-ui.html`
- MySQL 8: `localhost:3306`

---

## Running Tests

### Backend Unit & Integration Tests
Uses H2 in MySQL compatibility mode (`application-test.yml`):
```bash
cd backend
mvn test
```

### Frontend Production Build Verification
```bash
cd frontend
npm run build
```
