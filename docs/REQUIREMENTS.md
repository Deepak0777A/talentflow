# TalentFlow requirements

The implementation order follows the recruitment dependencies.

1. Establish the build baseline, close authentication and ownership gaps, and prepare additive database migrations.
2. Enforce company membership and extend the job lifecycle and applicant pipeline.
3. Implement interviews, offers, and delivery of their notifications.
4. Add consent-based résumé analysis, explainable matching, semantic search, interview preparation, and a career assistant with retrieval.
5. Add reliable Kafka delivery, private object storage, and recruitment analytics.
6. Complete the frontend journeys, operational verification, and deployment documentation.

Gemini Developer API through Spring AI is the sole generation and embedding provider. PostgreSQL with pgvector is the vector store. AI and its dependencies are optional for the normal recruitment workflow. See [progress](PROGRESS.md) for verified completion and remaining work.
