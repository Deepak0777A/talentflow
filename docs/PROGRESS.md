# TalentFlow progress

## Implemented

- Audited service boundaries and retained the existing React frontend, gateway, and Java 21 application modules.
- Added hashed refresh token rotation, single-use SMTP password recovery, and profile ownership checks.
- Added company owners and owner-granted recruiter access. Job changes, applicant review, stage transitions, and résumé reads use company checks. Platform admins retain their separate permissions.
- Added job deadlines and admission checks for expired, closed, draft, or imported jobs.
- Added an expanded default application pipeline, transactional stage history, optimistic versioning, and a database uniqueness constraint for one application per candidate and job.
- Preserved the Gemini job draft route and added structured responses, request limits, a circuit breaker, and bounded SDK calls.
- Added opt-in Gemini embeddings and a Job Service pgvector migration, freshness checks, keyword fallback, public-listing career retrieval, and interview practice in the React app.
- Added consent-based PDF and DOCX résumé analysis with editable draft results. Candidates can use confirmed skills from the draft or enter their own skills to find open jobs ranked by skill coverage and experience.
- Added optional SMTP, Gemini, vector, and service datasource settings for native and Compose deployments.

## Remaining work

| Phase | Work still open |
| --- | --- |
| Account and data security | Email verification, durable account deletion and retention across service boundaries, immediate access-token revocation, service-specific credentials and mTLS, broader audit coverage, MIME content inspection, and private object storage |
| Company management | Invitations, company verification, explicit activation and deactivation, company admins, hiring managers, interviewers, and permission assignments |
| Job lifecycle | Published, paused, archived and expiration transitions, duplication, publishing history, screening questions, skill tiers, work modes, currency, experience range, and available openings |
| ATS | Configurable pipelines, recruiter notes, tags, evaluation and comparison, screening responses, rejection details, protected dashboard, and paginated recruiter lists |
| Interviews and offers | Scheduling, concurrent conflict prevention, interviewer availability, feedback, workflows for approval and acceptance, opening reservations, revisions, PDFs, expiration, invitations, and reminders |
| Additional AI | Persist candidate-confirmed résumé fields, add qualification alignment to matching, support résumé-based interview personalization with consent, refine hybrid ranking, and add long-running task state, deployment-wide quotas, reindex coordination, and token reporting |
| Events and storage | Transactional outbox, idempotent Kafka consumers, dead-letter routing, retries, compensation, event versioning, real-time notifications and preferences, reliable email delivery, object storage, and malware scanning |
| Database, analytics, and operations | Provision and migrate separate service-owned databases, add migrations for the remaining schemas, build company-wide analytics and reporting, complete CI environment coverage, and verify the full Compose deployment |

## Verification environment

- 217 backend tests passed across the service modules, including 101 Job Service tests. The frontend passed lint, production build, and 13 unit tests.
- Three Playwright tests passed in Edge, including résumé consent, draft editing, and candidate matching. A separate mocked browser smoke test covered career search fallback, cited-job navigation, interview practice, and application stage history. Automated AI tests use mock responses. An offline startup test verified the optional Spring AI chat and embedding configuration.
- A native Windows test ran six services through the gateway against a temporary PostgreSQL database with Gemini disabled. It verified profile privacy, cross-company job and applicant permissions, duplicate and expired application rejection, stage history, keyword fallback, deterministic skill scoring, and graceful unavailability of Gemini analysis. The temporary services and database were cleaned up after the test.
- Compose configuration validation passed. The local PostgreSQL installation lacks pgvector. Deployment of the pgvector migration, live Gemini generation and similarity search, and live SMTP delivery still need verification.


## Recovery verification on 7 December 2026

- Restored the earlier TalentFlow implementation from local Git tree `77c38f6909bc4cbb0defb2de68b59994704ddcf7`. The tree remains under `refs/recovery/talentflow-77c38f6`. Recovered 43 missing files and updated 64 existing files. A local backup preserves the original edits and index.
- Backend tests passed in an isolated PostgreSQL 17 cluster. The 217 tests covered all seven HTTP modules plus Eureka and Config Server. AI tests used mocked responses. All seven HTTP modules packaged successfully. Two supplemental tests in the isolated copy passed for citation validation and structured interview preparation.
- Frontend lint, the production build, 13 unit tests, and four browser checks passed. Browser coverage included sign-in, registration and password recovery forms, résumé review and consent, and job matching.
- Compose configuration passed validation with the vector override. The isolated PostgreSQL server reported that pgvector is unavailable. Live Gemini, live similarity queries, and external SMTP verification remain pending.


The recovery gateway check passed registration, sign-in, one-use password recovery with a loopback SMTP fixture, company authorization, stage history, duplicate and expired application protection, and keyword and skill fallback with Gemini disabled.

## Portfolio changes after recovery

- Added company-authorized per-job recruitment funnels, an inclusive application date filter, time-to-hire averages with sample counts, and CSV export.
- Persisted inbox job-alert visibility for each authenticated account. The Profile and Notifications screens share the saved setting. Flyway creates the preference table without changing existing notifications.
- Updated the README and API documentation to distinguish inherited functionality, recovered changes, and the latest additions.

These additions have static verification only. Interview scheduling, offers, email verification, persisted résumé profiles, company-wide analytics, real notification dispatch preferences, transactional outbox, Kafka deduplication, and full database separation are still pending.


## TalentFlow identity and namespace

Java source and test packages use com.talentflow. Maven coordinates, Spring application IDs, Config Server resource names, local container names, CI image labels, Swagger titles, and frontend branding use TalentFlow. The database defaults apply to fresh installations and connection overrides remain available for existing data. This revision received static checks only.
