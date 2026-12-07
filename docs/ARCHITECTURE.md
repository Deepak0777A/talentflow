# TalentFlow architecture

TalentFlow builds on the Job Portal repository by [Om Naphade](https://github.com/OmNaphade/job-portal). The existing gateway, services, React application, and operational tooling are the starting point.

```mermaid
flowchart LR
    UI[React] --> Gateway[API Gateway]
    Gateway --> Auth[Auth]
    Gateway --> Users[User profiles]
    Gateway --> Companies[Companies]
    Gateway --> Jobs[Jobs]
    Gateway --> Applications[Applications]
    Gateway --> Notifications[Notifications]
    Auth --> Users
    Applications --> Jobs
    Jobs --> Companies
    Applications --> Kafka
    Kafka --> Notifications
    Jobs --> Gemini[Gemini Developer API through Spring AI]
    Jobs --> Vectors[(PostgreSQL and pgvector)]
```

Java 21, Spring Boot 3.5.11, Spring Cloud 2025.0.1, and Spring AI 1.1.8 are the current repository versions. Spring Cloud 2025.0 targets Spring Boot 3.5. Dependency upgrades should follow a demonstrated compatibility or security need. [Spring Cloud compatibility](https://spring.io/projects/spring-cloud)

Keep company membership in Company, listings and public search in Job, and candidate workflow in Application. Cross-service operations should use service APIs or durable business events. Keep Gemini integration in the services that own the data they send. Introduce a new service only when there is a distinct ownership or operational requirement.

An application request validates job availability with Job Service using the caller's bearer token. Recruiter access flows from Application through Job to Company, which makes the membership decision. Public listings and private application records remain separate. Calls to the authorization dependencies have bounded connect and read timeouts and fail closed.

```mermaid
sequenceDiagram
    participant R as Recruiter
    participant A as Application
    participant J as Job
    participant C as Company
    R->>A: Move application to a stage
    A->>J: Check recruitment access with bearer token
    J->>C: Check membership for owning company
    C-->>J: Access decision
    J-->>A: Access decision
    A->>A: Validate transition and save versioned row and history
    A-->>R: Updated application
```
