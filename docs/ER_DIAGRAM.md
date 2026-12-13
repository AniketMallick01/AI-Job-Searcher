# Database Architecture & Entity-Relationship Diagram

## Relational Schema Overview

The MySQL 8 database is managed via **Flyway** (`backend/src/main/resources/db/migration/V1__initial_schema.sql`) and consists of **27 normalized tables** with strict foreign key constraints, composite unique indexes, and query-optimized indexes.

```mermaid
erDiagram
    users ||--o| user_profiles : "has profile"
    users ||--o| user_preferences : "has preferences"
    users ||--o| admin_users : "optional admin"
    users ||--o{ verification_tokens : "has tokens"
    users ||--o{ resumes : "uploads versions"
    users ||--o{ user_skills : "possesses"
    users ||--o{ education : "has"
    users ||--o{ work_experience : "has"
    users ||--o{ projects : "builds"
    users ||--o{ certifications : "holds"
    users ||--o{ saved_jobs : "saves"
    users ||--o{ job_applications : "submits"
    users ||--o{ job_recommendations : "receives"
    users ||--o{ ats_reports : "generates"
    users ||--o{ notifications : "receives"
    users ||--o{ audit_logs : "triggers"
    users ||--o{ ai_usage_logs : "consumes"

    resumes ||--o| resume_extracted_data : "parsed into"
    skills ||--o{ user_skills : "referenced by"
    skills ||--o{ job_skills : "required by"

    companies ||--o{ jobs : "posts"
    job_categories ||--o{ jobs : "categorizes"
    jobs ||--o{ job_skills : "requires"
    jobs ||--o{ job_recommendations : "recommended in"
    jobs ||--o{ saved_jobs : "saved in"
    jobs ||--o{ job_applications : "applied via"
    jobs ||--o{ job_reports : "flagged in"
    jobs ||--o{ ats_reports : "optional target"

    ats_reports ||--o{ ats_report_details : "contains findings"
```

## Table Inventory

1. `users` — Core identity, role, email verification & account state.
2. `verification_tokens` — Time-limited email verification and password reset tokens.
3. `user_profiles` — Contact info, summary, links, experience years, completion percentage.
4. `user_preferences` — Target roles, industries, locations, employment types, salary range, notification prefs.
5. `resumes` — Versioned resume files (PDF/DOCX/DOC), active flag, raw extracted text.
6. `resume_extracted_data` — Structured JSON + normalized fields extracted from each resume version.
7. `skills` — Canonical skill taxonomy (technical & soft skills).
8. `user_skills` — Candidate-to-skill mapping with proficiency & years.
9. `education` — Candidate academic qualifications.
10. `work_experience` — Candidate employment history.
11. `projects` — Candidate technical/portfolio projects.
12. `certifications` — Candidate professional certifications.
13. `companies` — Employer directory with verification status.
14. `job_categories` — Domain categories (Backend, AI/ML, Cloud, Frontend, etc.).
15. `jobs` — Job listings with source transparency (`INTERNAL`, `EXTERNAL_API`, `SAMPLE_DEMO`).
16. `job_skills` — Required/preferred skills per job with weights.
17. `job_recommendations` — Cached compatibility scores (0–100), breakdown, matched/missing skills, explanations.
18. `saved_jobs` — Candidate bookmarked opportunities.
19. `job_applications` — Application pipeline (`SAVED` through `SELECTED`/`REJECTED`), notes, reminders, status history.
20. `ats_reports` — Persisted ATS analysis scores and disclaimer.
21. `ats_report_details` — Granular matched/missing keywords, skills, formatting checks, suggestions.
22. `notifications` — In-app and email-dispatchable user alerts.
23. `admin_users` — Elevated admin metadata and assignment tracking.
24. `audit_logs` — Security and administrative action trail.
25. `job_reports` — User-submitted reports for suspicious or expired listings.
26. `ai_usage_logs` — LLM vs fallback execution metrics, token usage, latency.
27. `app_settings` — Admin-configurable runtime platform parameters.
