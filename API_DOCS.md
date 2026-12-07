# TalentFlow API and architecture

The API gateway listens on port 8080 by default. Applications use bearer JWTs, service-level authorization, and company membership checks. Direct service access belongs on the internal network.

| Area | API prefix | Business workflows |
| --- | --- | --- |
| Authentication | `/api/auth` | Sign-up, sign-in, refresh-token rotation, sign-out, profile lookup, and password recovery |
| User profiles | `/api/users` | Profile details, skills, and avatars |
| Companies | `/api/companies` | Company records, owners, and recruiter membership |
| Jobs | `/api/jobs` | Listings, deadlines, keyword search, bookmarks, imports, and optional AI |
| Applications | `/api/applications` | Applying, stage transitions, history, withdrawal, private résumés, and recruiter reports |
| Notifications | `/api/notifications` | Inbox, unread counts, read state, and inbox visibility preferences |
| Monitoring | `/api/monitoring/summary` | Platform-admin service health and metrics |

[Endpoint details and examples](docs/API.md) · [Security model](docs/SECURITY.md) · [Architecture diagram](docs/ARCHITECTURE.md)

## Caching

Public listing responses may use gateway HTTP caching and Redis-backed service caching. Candidate records, recruiter reports, and AI analysis use private access checks and bypass shared response caching. See [development configuration](docs/DEPLOYMENT.md) for the relevant runtime settings.

## OpenAPI

The business services expose Swagger UI directly at `/swagger-ui/index.html` where enabled by the active profile. Use the platform gateway for normal client requests.
