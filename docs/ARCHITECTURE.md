# CareerPulse AI — Software Architecture

## 1. System Overview

**CareerPulse AI** is a modular monolith built with **Spring Boot 3 (Java 21)**, **MySQL 8**, and **React 18 + Tailwind CSS**, designed with strict domain boundaries so individual AI or ingestion modules can scale independently.

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        React 18 SPA (Vite + Tailwind)                   │
│  Job Seeker Workspace │ ATS Studio │ AI Assistant │ Admin Console      │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ HTTPS / REST (JSON + Multipart + PDF)
                                │ Axios + JWT Bearer + Rate-Limit Headers
┌───────────────────────────────▼─────────────────────────────────────────┐
│                     Spring Boot 3 REST API Layer                        │
│  Spring Security (Stateless JWT, RBAC: JOB_SEEKER / ADMIN)              │
│  Bucket/Sliding-Window Rate Limiter │ Global @RestControllerAdvice      │
├─────────────┬─────────────┬──────────────┬──────────────┬───────────────┤
│ Auth & User │ Resume &    │ AI Engine &  │ Jobs, Recs   │ Admin, Audit  │
│ Profile     │ Extraction  │ ATS Analyzer │ & Tracker    │ & Notify      │
│             │ (PDFBox/POI)│ (LLM + NLP)  │              │               │
├─────────────┴─────────────┴──────────────┴──────────────┴───────────────┤
│                   Spring Data JPA / Hibernate + Caffeine Cache          │
├─────────────────────────────────┬───────────────────────────────────────┤
│          MySQL 8.0              │      External Integrations            │
│      (Flyway Managed)           │  - OpenAI-compatible LLM API          │
│      27 Normalized Tables       │  - External Job Board APIs            │
│                                 │  - SMTP Mailer (optional)             │
└─────────────────────────────────┴───────────────────────────────────────┘
```

## 2. Core Architectural Modules

| Module | Package | Responsibility |
|---|---|---|
| **Security & Auth** | `com.careerpulse.security`, `com.careerpulse.auth` | Registration, BCrypt hashing, email verification tokens, password reset, JWT issuance/validation, RBAC (`ROLE_JOB_SEEKER`, `ROLE_ADMIN`). |
| **User Profile** | `com.careerpulse.user` | Personal details, preferences, education, work experience, projects, certifications, skills, dynamic profile completion scoring. |
| **Resume & Parser** | `com.careerpulse.resume` | Safe file upload validation (PDF/DOCX/DOC magic bytes & size limit), version management, Apache PDFBox/POI text extraction, structured extraction persistence. |
| **AI Intelligence** | `com.careerpulse.ai` | Configurable OpenAI-compatible REST client + deterministic Java NLP/TF-IDF fallback engine, token/latency logging (`ai_usage_logs`), strictly grounded rewriting guardrails. |
| **Job & External Sync** | `com.careerpulse.job` | Job CRUD, company/category taxonomy, multi-criteria filtering & pagination, job reporting, configurable external job feed ingestion (`EXTERNAL_API`). |
| **Recommendation Engine** | `com.careerpulse.recommendation` | Multi-factor weighted compatibility scoring (0–100) across skills (40%), role/description relevance (25%), experience (15%), education (10%), and preferences (10%), with transparent explanations. |
| **ATS Analyzer** | `com.careerpulse.ats` | Resume vs. target JD analysis across skills, keywords, experience, education, formatting, section completeness, contact validation, and styled PDF export. |
| **Application Tracker** | `com.careerpulse.application` | Saved jobs, pipeline statuses (`SAVED` → `SELECTED`/`REJECTED`), timeline audit history, notes, interview scheduling & reminders. |
| **Notification Engine** | `com.careerpulse.notification` | In-app notifications + configurable SMTP email dispatch for matches, status updates, interview reminders, and analysis completion. |
| **Admin Console** | `com.careerpulse.admin` | Platform analytics, user management, job/company/category governance, fraud report moderation, AI usage monitoring, runtime settings. |

## 3. Graceful AI Degradation Strategy

Every AI-powered feature routes through `AiOrchestrationService`:
1. Checks `app.ai.enabled` and whether `OPENAI_API_KEY` is configured.
2. When available, invokes the configured LLM endpoint with strict JSON schemas and anti-fabrication system prompts, recording latency and token usage in `ai_usage_logs`.
3. When unavailable, rate-limited, or unconfigured, seamlessly executes the deterministic **Java NLP & Skill-Taxonomy Engine** (`NlpHeuristicEngine`), marking `fallbackUsed = true` so the platform remains 100% functional offline or without paid API keys.

## 4. Security & Integrity Principles

- **Zero Fabrication Guarantee**: AI improvement prompts explicitly forbid inventing employers, dates, degrees, certifications, or metrics. Job listings clearly distinguish `INTERNAL`, `EXTERNAL_API`, and `SAMPLE_DEMO` sources.
- **Estimated ATS Disclaimer**: Every ATS report carries an explicit notice that scores are estimated compatibility indicators, not proprietary employer ATS algorithms.
- **Defense in Depth**: BCrypt (cost 10+), stateless JWT, `@Valid` DTO validation, Hibernate parameterized queries, extension + content-type + size upload validation, path traversal sanitization, per-IP/user rate limiting, and sanitized error responses.
