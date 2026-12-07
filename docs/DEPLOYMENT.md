# Development and deployment

Use the [existing startup guide](../STARTUP.md) for local services. Open the root `pom.xml` in IntelliJ with JDK 21 and run each service's main class using the dev profile and its configured PostgreSQL connection. In the `frontend` folder, launch `npm.cmd run dev` from VS Code. Stop each process from the IDE or terminal that started it.

The inherited Compose files remain available. Use a separate environment file per deployment and supply production secrets outside the repository. See [Gemini architecture](AI_ARCHITECTURE.md) and [database migration](DATABASE.md) before changing either runtime.

Configure Auth with `SMTP_HOST`, `SMTP_PORT`, `MAIL_FROM`, `MAIL_USERNAME`, and `MAIL_PASSWORD` to enable password-recovery delivery. Verify SMTP against a development mailbox before enabling it in production. The Auth health endpoint omits the optional mail probe by default. Set `AUTH_MAIL_HEALTH_ENABLED=true` to include it.

On native PostgreSQL, provision pgvector in the Job database before setting `TALENTFLOW_VECTOR_ENABLED=true`. For a new Compose deployment, `docker compose -f docker-compose.yml -f docker-compose.vector.yml up -d` selects a PostgreSQL 16 image with pgvector. Back up and verify compatibility before using the override with an existing PostgreSQL volume. The ordinary startup path can leave the vector flag off. Stop a Compose development run with `docker compose stop` to keep its data.
