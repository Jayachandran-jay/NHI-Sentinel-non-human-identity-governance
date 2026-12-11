# NHI Sentinel — Security Review Summary

## Verified Controls

1. **Zero Secret Persistence**:
   - AWS integration uses STS `AssumeRole` with `ExternalId` and temporary session credentials (`AwsStsConnectionValidator`, `AwsIamDiscoveryConnector`, `AwsIamRemediationExecutor`).
   - No long-lived AWS secret keys, passwords, or session tokens are persisted in PostgreSQL or exposed in frontend code.
   - `ExternalId` values returned in `CloudAccountResponse` are masked via `SecretMasker.maskExternalId(...)`.

2. **Authentication, RBAC & Rate Limiting**:
   - Passwords hashed with BCrypt (cost factor 12).
   - Stateless HMAC-SHA256 JWT authentication (`JwtService`, `JwtAuthenticationFilter`).
   - Sliding-window per-IP rate limiting on `/api/v1/auth/login` and `/api/v1/auth/register` (`AuthRateLimitFilter`).
   - Method-level RBAC enforced via `@PreAuthorize` across `ADMIN`, `SECURITY_ANALYST`, `APPROVER`, and `AUDITOR`.

3. **Tenant Isolation**:
   - Every tenant-owned table includes `organization_id` and foreign-key/unique constraints.
   - `TenantContext` is populated per-request from the verified JWT and cleared in a `finally` block.
   - Cross-tenant resource lookups return `404 ResourceNotFoundException` without leaking existence.

4. **Safe Remediation & Approval Binding**:
   - Default operational mode is `OBSERVE`.
   - Approvals bind cryptographically (`SHA-256`) to `actionType`, `identityId`, and canonical `targetParameters`.
   - Stale-plan detection rejects execution (`409 STALE_REMEDIATION_PLAN`) if the identity was re-observed after plan creation or the plan expired.
   - Destructive decommissioning requires `ADMIN` role, `APPROVED` status, and explicit `confirmDecommission=true`.

5. **Error Handling & Injection Prevention**:
   - `server.error.include-stacktrace: never` and `GlobalExceptionHandler` prevent internal stack traces from reaching API consumers.
   - All database access uses parameterized Spring Data JPA / Hibernate queries.
   - Frontend uses React JSX escaping (no `dangerouslySetInnerHTML` or `eval`).

## Production Hardening Recommendations
- Replace the development `JWT_SECRET` in `.env` with a 64+ character secret stored in a secrets manager.
- Restrict `CORS_ALLOWED_ORIGINS` to the production HTTPS domain.
- Terminate TLS at a reverse proxy / load balancer in front of `frontend` and `backend`.

