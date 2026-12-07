# TalentFlow

TalentFlow is a Java recruitment workspace. Candidates discover openings, review résumés, and track applications. Recruiters manage their company's jobs, move applicants through hiring stages, and export recruitment reports. Platform administrators manage users and monitor service health.

## Architecture

```mermaid
flowchart LR
    React --> Gateway
    Gateway --> Auth
    Gateway --> Profiles
    Gateway --> Company
    Gateway --> Jobs
    Gateway --> Applications
    Gateway --> Notifications
    Applications --> Jobs
    Jobs --> Company
    Applications --> Kafka
    Kafka --> Notifications
    Jobs --> Gemini
    Jobs --> Vector[(PostgreSQL + pgvector)]
```

The backend uses Java 21, Spring Boot, Spring Cloud Gateway, Spring Security, Eureka, and Config Server. React and Vite provide the web client. Maven modules use `com.talentflow:talentflow-<service>` coordinates. PostgreSQL owns persisted records, Redis backs selected caches, and Kafka carries application-status events to the inbox.

## Business workflows

| Role | Implementation |
| --- | --- |
| Candidate | Search and bookmark jobs, apply to an eligible listing, upload a private résumé, track stage history, and manage inbox visibility. |
| Recruiter | Manage jobs within the owning company, review applicants, move supported stages, and export date-filtered funnel metrics and time-to-hire reports. |
| Platform administrator | Manage accounts, assign company ownership, and inspect health and service metrics. |

The inherited application supplied the service topology, listings, application submission, and basic notifications. TalentFlow adds backend ownership checks, hashed rotating refresh tokens, one-use password recovery, application eligibility, stage history, concurrency protection, recruiter analytics, account-scoped inbox preferences, and Gemini workflows.

## AI and data

Spring AI uses Gemini for editable job drafts, consent-based résumé analysis, career guidance grounded in open listings, and interview practice. Gemini embeddings power the optional pgvector index. Keyword search and exact skill matching remain available when AI is disabled. Set `GEMINI_API_KEY` and `SPRING_AI_MODEL_CHAT=google-genai` on the Job Service to enable generation. [AI design](docs/AI_ARCHITECTURE.md)

The default database for fresh installations is `talentflow_db`. Compose supports service-specific datasource overrides. Application history, notification preferences, and the optional vector index use separate Flyway histories. [Data ownership and existing installations](docs/DATABASE.md) · [Kafka event delivery](docs/EVENTS.md)

## Development

Use JDK 21, Maven, PostgreSQL, and Node.js. Open the root Maven project in IntelliJ and use the `dev` profile. Run `npm ci` and `npm run dev` in `frontend`. Configure backend `SPRING_DATASOURCE_*` variables and a shared `JWT_SECRET`. Set `VITE_API_BASE_URL` to the gateway URL for direct local development.

[Local startup](STARTUP.md) · [Environment template](.env.example) · [API overview](API_DOCS.md) · [Progress and verification](docs/PROGRESS.md)

## Attribution and license

TalentFlow builds on [Job Portal Platform](https://github.com/OmNaphade/job-portal) by Om Naphade. The original project is licensed under MIT.
