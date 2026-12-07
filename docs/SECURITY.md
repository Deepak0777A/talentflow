# Security

The gateway validates bearer tokens before forwarding protected requests. Each owning service also authenticates requests and must enforce access to the requested record. The gateway and frontend are additional controls. Company permissions belong to memberships, separate from the platform administrator role.

Public auth routes are restricted to exact POST paths. Password recovery sends a one-time SMTP code after commit. The code and rotated refresh tokens are stored as hashes. Existing refresh tokens issued before rotation support require signing in again. Password changes and account deletion invalidate the associated refresh tokens. Access JWTs expire after 15 minutes. Revocation across all services for already issued access JWTs remains pending.

Set `RATE_LIMIT_TRUSTED_PROXY_ADDRESSES` on the gateway to the exact addresses of trusted proxies when enabling forwarded client IP handling. The default uses the peer address. Company ownership controls company edits and recruiter grants. Existing self-assigned recruiter rows have no automatic access. Administrators should assign owners to verified legacy companies and have owners review and re-grant memberships.

Application records, history, and résumés enforce candidate ownership or authorized recruitment access. Direct service ports belong on a trusted network. Delegated bearer checks authenticate the current actor. Service identity with mTLS and a cross-service account deletion workflow remain pending.

The résumé analysis route requires candidate authentication for uploads and explicit consent for the separate Gemini request. The upload is parsed in memory. No extraction or analysis result is stored in a shared cache. Candidate job matching uses public listings and excludes protected personal characteristics from its score.
