# Run TalentFlow locally

Use Java 21, Maven, Node.js, PostgreSQL, and Redis for the cache-enabled services. Kafka is used for application notifications. Start services from IntelliJ or through the included Compose configuration.

## Native development

1. Provision PostgreSQL and configure the service datasource. A fresh installation uses `talentflow_db` by default. See the [database guide](docs/DATABASE.md) for separate databases and for retaining an existing installation.
2. Open the root Maven project in IntelliJ. Use the `dev` profile and the main class for each service under `com.talentflow`. Start with the gateway and the services needed for the workflow.
3. Run `npm ci` then `npm run dev` from `frontend`. Set `VITE_API_BASE_URL=http://localhost:8080` when the development browser connects directly to the gateway.

A command-line backend build from the repository root can use `mvn package -DskipTests`. Maven artifacts use `com.talentflow:talentflow-<service>`. Use the IntelliJ entry point or Spring Boot run goal to launch a service.

| Service | Default port |
| --- | --- |
| API Gateway | 8080 |
| Auth | 8081 |
| User | 8082 |
| Job | 8083 |
| Company | 8084 |
| Application | 8085 |
| Notification | 8086 |
| Eureka | 8761 |
| Config Server | 8888 |

## Configuration

- Configure `JWT_SECRET` and the datasource credentials on the backend. Keep private environment files out of version control.
- Set the Job Service's `GEMINI_API_KEY` and `SPRING_AI_MODEL_CHAT=google-genai` to enable generation. Enable the optional vector index only after providing pgvector. [AI setup](docs/AI_ARCHITECTURE.md)
- Configure Auth SMTP when enabling password recovery. For deployment variables, see the [environment guide](ENVIRONMENTS.md) and [environment template](.env.example).

## Compose

Use `docker compose --env-file env/dev.env -p talentflow-dev up -d --build` with the environment file prepared from `env/dev.env.example`. API services are reachable internally by their Compose service names. The default local PostgreSQL host mapping in the full Compose file is 5433. Existing installations should continue using their existing database and Compose project names until a planned migration. Stop a Compose run with `docker compose stop`.
