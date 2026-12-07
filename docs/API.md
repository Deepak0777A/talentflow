# API reference

Use the API gateway on port 8080. The inherited endpoint inventory and examples are in [API_DOCS.md](../API_DOCS.md). Authentication uses the existing JWT bearer token. Gemini drafting is available to recruiters and platform admins at `POST /api/jobs/ai/description`. It returns an editable job description and does not create a listing.

| Method and path | Behavior |
| --- | --- |
| `POST /api/auth/refresh` | Exchanges an unexpired, unused refresh token and returns a replacement. A consumed token returns 401 |
| `POST /api/auth/password-reset/request` | Returns 204 and sends a code when SMTP is configured and the account exists |
| `POST /api/auth/password-reset/confirm` | Consumes the code, updates the password, and revokes existing refresh tokens |
| `PUT /api/companies/{id}/owner?userId={userId}` | Assigns a company owner as a platform admin |
| `GET /api/companies/{id}/recruitment-access` | Checks company membership and returns 204 on success |
| `GET /api/jobs/{id}/application-availability` | Confirms an open internal job before its deadline as a candidate |
| `GET /api/jobs/{id}/recruitment-access` | Checks access to jobs in the owning company |
| `GET /api/applications/{id}/history` | Returns authorized stage history, including UTC occurrence timestamps |
| `GET /api/jobs/search/semantic?q={query}` | Returns jobs and `mode`, with `semantic` or `keyword`. Accepts location, job type, minimum salary, and maximum experience |
| `POST /api/jobs/ai/career` | Generates a candidate answer grounded in open listings. The body contains `question` and optional `previousQuestion` |
| `POST /api/jobs/ai/interview/{jobId}` | Generates technical, behavioral, and scenario practice prompts for an open job. The body contains `experienceLevel` |
| `POST /api/jobs/ai/resume/text` | Extracts text from a candidate's PDF or DOCX uploaded in a multipart field named `file`. Works without Gemini |
| `POST /api/jobs/ai/resume/analysis` | Returns a structured, editable draft from `text` with `consent: true` |
| `POST /api/jobs/ai/matches` | Ranks public listings by `skills` and optional `experienceYears`. With `useGemini: true`, tries embedding-based retrieval first |

Drafting accepts `title`, `location`, `jobType`, `skills`, and `experienceRequired`. A valid response contains `description`, `responsibilities`, and `qualifications`. Direct AI endpoints return 503 when unavailable and 429 when the local request allowance is exhausted.


## Recruitment reports and preferences

| Method and path | Behavior |
| --- | --- |
| GET /api/applications/analytics/jobs/{jobId} | Returns a company-authorized per-job funnel, hire rate, and mean recorded time to hire. Optional from and to dates select applications by application date, inclusive. |
| GET /api/applications/analytics/jobs/{jobId}/csv | Exports the same metrics for the same cohort. |
| GET /api/notifications/preferences | Reads the caller's inbox preferences. Job alerts are visible by default. |
| PUT /api/notifications/preferences | Sets jobAlertsVisible for the authenticated account. |

A funnel stage counts each application at most once, using recorded history and the current stage. Time to hire uses applications with both applied and hired timestamps in stage history. Older applications with incomplete history may contribute to stage counts while remaining outside the duration sample. Preference changes affect inbox visibility across the user's devices.
