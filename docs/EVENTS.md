# Business events

The inherited Application Service publishes application status changes to `application-events`. Notification Service consumes that topic and records an in-app notification. The existing event path does not provide a durable outbox or consumer deduplication.

Use versioned event envelopes with an event ID, occurrence time, correlation ID, type, and aggregate ID as new workflows are implemented. Keep publishing tied to a committed domain transaction through an outbox. Consumers must be idempotent and report repeated failures. Candidate documents and secrets do not belong in event payloads.
