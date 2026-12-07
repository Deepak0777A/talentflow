# Database ownership and migration

The inherited deployment defaults point all six business services at one `talentflow_db`. Each service owns the tables indicated below. `init-db.sql` creates separate logical databases, while the existing datasource configuration determines where services actually connect.

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ PASSWORD_RESET_TOKENS : owns
    PROFILES ||--o{ USER_SKILLS : declares
    SKILLS ||--o{ USER_SKILLS : describes
    COMPANIES ||--o{ RECRUITERS : includes
    JOBS ||--o{ JOB_SKILLS : requires
    JOBS ||--o{ SAVED_JOBS : saved
    JOBS ||--o{ APPLICATIONS : referenced_by
    USERS ||--o{ NOTIFICATIONS : receives
```

The diagram includes logical references that cross service boundaries. PostgreSQL foreign keys belong inside service boundaries. Existing deployments need a backup, a verified restore, separate application roles, and a planned data copy before switching datasource URLs. Keep the shared database available for rollback until counts and representative records reconcile. Use Flyway for new versioned schema changes. Never remove an existing database as part of startup.

## Available migrations

- Application migration V1 adds optimistic versioning, one application per candidate and job, and `application_stage_history` in the Application database. Existing rows are preserved. Review historical duplicates before deploying with `SELECT job_id, user_id, count(*) FROM applications GROUP BY job_id, user_id HAVING count(*) > 1;`. The unique index blocks the migration if duplicates need a business decision. Historic stage changes cannot be reconstructed from the current status field.
- Optional Job vector migration V1 installs pgvector or reuses an existing installation. It creates a 768-dimensional vector table with a cosine HNSW index and separate Flyway history. The application role needs access to the provisioned extension and its own schema. The vector table stores a model identifier and a hash of the public indexed content per job.
- The company owner and recruiter authorization fields and the job deadline field are additive Hibernate changes. A service-by-service baseline for the inherited schema remains pending. The Compose datasource overrides let you select explicitly provisioned credentials using `AUTH_DB_NAME`, `AUTH_DB_USER`, `AUTH_DB_PASSWORD`, and the corresponding `USER`, `JOB`, `COMPANY`, `APPLICATION`, and `NOTIFICATION` prefixes.

```mermaid
erDiagram
    APPLICATIONS ||--o{ APPLICATION_STAGE_HISTORY : records
    JOBS ||--o{ TALENTFLOW_JOB_EMBEDDINGS : indexed_by_model
```


Notification migration V1 creates notification_preferences with one row per user ID. The table uses the service's own Flyway history and preserves existing notification records. Recruitment analytics reads applications and their stage history and adds no tables.


## Existing databases after the rebrand

The new names apply to fresh installations. Keep any existing database in place and set each service's SPRING_DATASOURCE_URL to it. Existing installations that use jobapp_db can set POSTGRES_DB=jobapp_db in Compose and retain their existing Compose project name so the same volume is selected. Set the per-service database variables to the original database names where those services already have separate databases. PostgreSQL initialization scripts run only when the data volume is initialized.
