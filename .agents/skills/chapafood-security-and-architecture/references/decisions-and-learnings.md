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
- **GitHub Actions `mvnw: Permission denied` on Windows Commits:** Maven Wrapper generated on Windows defaults to Git mode `100644`, failing on Linux CI runners with exit `126`. Always mark `mvnw` and `.sh` scripts executable in Git (`git update-index --chmod=+x`) and guard with `chmod +x mvnw` in CI workflows.
- **Branching & Push Consent:** Work exclusively on `dev` (not `main`) and NEVER execute `git push` without explicit approval from the user.

## 2026-12-17 (Cont.) — Next.js 15 BFF Shell & Java 21 + Rust Architecture Split
- **Zero-Token Exposure in Next.js 15 / React 19 RSC:** Keep Edge-safe constants (`backend.ts`) separate from `next/headers` (`server-session.ts` wrapped in `React.cache`). Read `cookies()` strictly inside the zero-argument server helper (`fetchSessionProfile()`) and never pass raw JWT strings as arguments to RSC helpers or Client Component props. Note: `next dev` emits React 19 RSC DevTools `D{"awaited":...}` chunks containing resolved `cookies()` in development HTML payloads ONLY, whereas production (`next build && next start`) strips all debug chunks (verified E2E with zero JWT leakage, cross-tenant `307` isolation, URL `?token=` stripping, and `token_version` revocation).
- **Java 21 + Rust Sidecar Pattern (`ADR-0002`):** Keep OLTP multi-tenant business logic, Flyway/JPA/RLS, RBAC, and WebSocket in Java 21. Isolate future Rust CPU-intensive workloads (Polars analytics, batch PDF/ESC-POS rendering, high-volume batch XML/crypto) in a dedicated local sidecar/worker behind a Hexagonal outbound port — never via in-process FFI/JNI that could panic and bring down the shared JVM across tenants.
