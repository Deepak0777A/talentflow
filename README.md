# TalentFlow

TalentFlow is a Java recruitment platform for candidates, recruiters, and platform administrators. Candidates can discover jobs, apply, and follow their applications. Recruiters can manage their own company's openings, move applicants through the hiring pipeline, and view per-job recruitment reports.

## Architecture

Java 21, Spring Boot, Spring Cloud Gateway, Eureka, Spring Config, Spring Security with JWT, PostgreSQL, Flyway, Kafka, Redis, React, and Vite. Spring AI uses the Gemini Developer API for generation and embeddings.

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
    Jobs --> Gemini
    Jobs --> Vector[(PostgreSQL with pgvector)]
    Applications --> Kafka
    Kafka --> Notifications
```

Each business service owns its tables. Local defaults share a PostgreSQL database, and Compose supports separate datasource settings per service. The application, notification preferences, and optional vector schemas have independent Flyway histories. Application status events use the existing Kafka topic to create in-app notifications. [Database and migrations](docs/DATABASE.md) · [Event delivery](docs/EVENTS.md)

## Functionality

| Inherited from Job Portal | Added in TalentFlow |
| --- | --- |
| React candidate and recruiter journeys, job search and imports, basic applications, in-app notifications, and service monitoring | Company ownership and recruitment authorization, private profile and résumé access, rotating refresh tokens, and SMTP password recovery |
| Gateway, discovery, configuration, and service modules | Job deadlines, application eligibility checks, stage history, duplicate protection, and optimistic locking |
| Kafka application-status notifications | Per-account job-alert visibility, plus recruiter hiring funnels, time-to-hire metrics, date filters, and CSV export |
| PostgreSQL job listings and keyword search | Editable AI job drafts, consent-based résumé analysis, explainable job matching, semantic search, interview practice, and a career assistant grounded in open jobs |

AI generation is optional. Keyword search and skill matching remain available with Gemini disabled. Résumé analysis sends reviewed text only after candidate consent. [AI architecture](docs/AI_ARCHITECTURE.md) · [API reference](docs/API.md)

## Local setup

1. Use JDK 21, Maven, Node.js, and PostgreSQL. Open the root Maven project in IntelliJ and use the dev profile. Start the gateway and the business services for the workflow you are using.
2. Configure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and a shared backend `JWT_SECRET`. Use the matching service URLs and Kafka/Redis settings if those integrations are enabled.
3. In `frontend`, run `npm ci` and `npm run dev`. Set `VITE_API_BASE_URL` to your API gateway, normally `http://localhost:8080`.
4. For optional generation, configure `GEMINI_API_KEY` and `SPRING_AI_MODEL_CHAT=google-genai` on the Job Service. Set `GEMINI_CHAT_MODEL` or `GEMINI_EMBEDDING_MODEL` to override the defaults. Enable `TALENTFLOW_VECTOR_ENABLED` once pgvector is available in the Job database. Configure the Auth Service SMTP environment for password recovery.

[Startup guide](STARTUP.md) · [Environment template](.env.example) · [Deployment settings](docs/DEPLOYMENT.md)

## Verification and limitations

The recovered snapshot passed backend, frontend, browser, and local gateway checks before the portfolio changes. The new analytics and preference workflows received static checks only. Live Gemini, pgvector, external SMTP, and end-to-end deployment of this revision still require verification. Interview scheduling, offer workflows, and durable Kafka delivery remain open. [Progress](docs/PROGRESS.md)

## Attribution and license

TalentFlow builds on [Job Portal Platform](https://github.com/OmNaphade/job-portal) by Om Naphade. The original project is licensed under MIT.
