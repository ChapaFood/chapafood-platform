# Accumulated Decisions & Security Learnings

Living log updated incrementally after each engineering milestone in ChapaFood / RestoSuite.

## 2026-12-10 — Kickoff & Multi-Tenant Foundation
- **Non-superuser PostgreSQL runtime role (`restosuite_app`):** PostgreSQL superusers and `BYPASSRLS` roles ignore Row-Level Security even with `FORCE ROW LEVEL SECURITY`. Always run both app runtime and Testcontainers tests under `NOSUPERUSER NOBYPASSRLS`.
- **Separate `TenantLookupPort` bean:** Do not implement `TenantLookupPort` on the same service that injects `TenantFlywayMigrator` to avoid Spring circular bean dependencies.
- **Hibernate `ddl-auto: none`:** Tenant-only entities (`users`, `roles`, `audit_logs`) do not exist in `master`, so `ddl-auto: validate` at boot would fail. Flyway owns all schema validation.

## 2026-12-10 — Scalable Per-Tenant RBAC & Swagger Alignment
- **Permissions over closed Role enums:** Storing `roles` and `role_permissions` inside each tenant schema and authorizing controllers with `hasAuthority('PERM_...')` allows restaurants to create custom roles (e.g., `COCINA`, `BARMAN`) without recompiling security filters.
- **Live session revocation (`token_version`):** Checking `token_version`, user status, role code, and active device binding inside `TenantResolutionFilter` immediately invalidates stale JWTs when staff are disabled or devices revoked.
- **Explicit fixed-device pre-authorization:** Never auto-bind an unknown `deviceFingerprint` on first login; require pre-registration via `DEVICES_MANAGE`.

## 2026-12-17 — Email + OTP 2FA, Global Hardening & URL Safety
- **Zero-tenant-input user login (`master.auth_directory`):** Staff enter only `email` + `password`; `master.auth_directory` routes to the right `tenant_schema` while keeping credentials inside isolated tenant schemas.
- **2-Step Email OTP (`master.auth_challenges`):** `POST /api/v1/auth/login` never returns a session token; it emits an opaque `challengeId` + 6-digit `SecureRandom` OTP stored as HMAC-SHA256 hash (`HmacSHA256`), single-use, max 5 attempts, 5-minute TTL, sent over SMTP (Mailpit in local Docker).
- **Anti-Timing & Anti-Oracle:** Constant-time dummy BCrypt runs when tenant/user is missing or locked, and password/device/lockout failures return uniform `401 invalid-credentials` externally.
- **URL Safety & `HttpOnly` Cookie:** Web sessions use `HttpOnly; Secure; SameSite=Strict` cookies; URL query parameters containing `token`, `access_token`, or `jwt` are actively rejected before auth filters.
- **Spring TransactionTemplate & Security Counter Pitfall (Pentest Catch):** Never throw a `RuntimeException` inside `TransactionTemplate.execute(...)` when persisting failed-attempt counters (`failed_login_attempts`, `locked_until`, OTP `attempts`, `consumed_at`). Spring rolls back the transaction on unchecked exceptions, silently resetting brute-force protection! Always commit the updated counter (`return null`) and throw `401` outside the transaction callback (verified in `LoginSecurityPentestTest`).
- **Fuzz-Safe Header Parsing & GlobalExceptionHandler:** Never invoke throwing `SchemaNameValidator.normalizeSlug(...)` directly in controller arguments without a handler; keep `IllegalArgumentException` mapped to `400` in `GlobalExceptionHandler` and delegate untrusted `X-Tenant-Slug` header validation inside `AuthenticationService` so malformed/SQLi headers return uniform `401` without ever leaking `500` stack traces.
- **Fast Docker Builds:** Avoid `mvnw dependency:go-offline` inside `Dockerfile` (downloads unused test/BOM trees and increases DNS failure risk); use BuildKit `--mount=type=cache,target=/root/.m2` with `-Dmaven.test.skip=true package`.
