# Recruitment business rules

Candidate actions derive identity from the authenticated user. Job and applicant management require membership in the owning company. An imported listing links applicants to its originating site and does not participate in the internal hiring pipeline.

The application workflow supports Applied, Screening, Shortlisted, Technical Interview, HR Interview, Final Review, Offer Released, Hired, Rejected, and Withdrawn. The existing direct shortlisting and hiring transitions are retained for earlier clients. A stage change goes through a validated transition, optimistic lock, and an audit row in the same transaction. A dedicated offer approval and capacity workflow is still pending. AI suggestions cannot advance or reject a candidate.

An application deadline is optional and stored as UTC. An expired, closed, draft, or imported job rejects new portal applications. Accepted applications remain available for authorized recruiters and candidates to review.
