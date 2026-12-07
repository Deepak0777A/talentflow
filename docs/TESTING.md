# Testing

Run Maven from the root against a disposable PostgreSQL database. Never run integration tests with credentials for a database that contains development or production data.

```powershell
.\job_service\mvnw.cmd -B -ntp test
Set-Location frontend
npm.cmd test
npm.cmd run build
```

The test harness can use a local PostgreSQL instance and the dev profile. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` for the test database. Set `SPRING_AI_MODEL_CHAT=none` for tests other than model wiring. AI endpoint tests mock model responses and require no Google credentials. Record test counts and environment limitations in [progress](PROGRESS.md).

Run the seven HTTP application modules with the disposable database and development profile. Run the Eureka and Config Server tests with their normal profiles. Setting `EUREKA_CLIENT_ENABLED=false` across the entire reactor removes the client components needed by Eureka's own context test.
