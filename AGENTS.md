# TalentFlow repository guide

Run the Maven reactor from the repository root with `job_service/mvnw.cmd` on Windows or `job_service/mvnw` on Linux. Use Java 21. The React application is in `frontend`. Check [deployment](docs/DEPLOYMENT.md) and [testing](docs/TESTING.md) before running integration tests.

- Keep writes within the service that owns the data. Use authenticated APIs and events for cross-service workflows.
- Preserve compatibility with existing clients and migrate existing PostgreSQL data in place.
- Use Spring AI with the Gemini Developer API for generation and embeddings. Store vector data in PostgreSQL with pgvector.
- Keep Gemini credentials on the backend. The ordinary recruiting workflow must start and run without AI credentials. Use mocked model responses in tests.
- Record completed work, actual test results, and remaining work in [progress](docs/PROGRESS.md).
