---
summary: >-
  Intrinsic engineering, security, multi-tenancy, and Peruvian compliance standards for
  the ChapaFood / RestoSuite repository.
---

# ChapaFood / RestoSuite — Engineering & Security Rules (Always On)

All code and changes in this repository MUST follow these non-negotiable standards:

## 1. Architecture & Language Boundaries
- **Code in English** (classes, methods, variables, endpoints); keep Peruvian business terms (`boleta`, `cortesia`, `ruc`) only when there is no clear English equivalent.
- **Modular Monolith (Spring Modulith) + Hexagonal Architecture** (`domain`, `application`, `infrastructure`) per bounded context. Every module change MUST preserve acyclic boundaries verified by `ModulithArchitectureTest`.
- **API-First:** Keep `docs/api/openapi-v1.yaml` and Springdoc `@Schema` / `@Parameter` annotations 100% synchronized with controller validation rules.

## 2. Strict Multi-Tenancy & PostgreSQL Defense in Depth
- **Fail-Closed Tenant Context:** Authenticated endpoints resolve the tenant exclusively from verified JWT claims (`tenant_id`, `tenant_slug`, `tenant_schema`) and verify consistency if `Host` subdomain or `X-Tenant-Slug` is present. Never fall back to a default tenant for tenant-scoped queries.
- **Schema + RLS Isolation:** Every tenant table MUST include `tenant_id`, `tenant_schema` (`CHECK (tenant_schema = '${tenantSchema}')`), `ENABLE ROW LEVEL SECURITY`, and `FORCE ROW LEVEL SECURITY` evaluated against `current_setting('app.current_tenant', true)`. Runtime DB user (`restosuite_app`) MUST stay `NOSUPERUSER NOBYPASSRLS`.
- **Flyway Dual Migrations:** Never mutate DB schemas manually. Place global catalog migrations in `db/migration/master` and per-restaurant migrations in `db/migration/tenant`. Inside tenant migrations updating/seeding RLS-protected tables, set `SELECT set_config('app.current_tenant', '${tenantSchema}', true);`.

## 3. Authentication, Navigation & OWASP ASVS L2 Security
- **Email + Password + OTP Verification:** Users sign in with email + password (auto-routed via `master.auth_directory` without exposing tenant slugs as required user input) followed by a time-limited, single-use, HMAC-hashed email OTP challenge (`master.auth_challenges`).
- **No Oracle / Timing Leaks:** Always execute dummy BCrypt verification when user/tenant is missing or locked, and return uniform `401` responses externally on auth failures while recording detailed reasons only in `audit_logs`.
- **Account Lockout & Rate Limiting:** Enforce IP rate limiting (bounded LRU Bucket4j) AND per-account progressive lockout (`failed_login_attempts`, `locked_until`).
- **Never Expose Tokens or Secrets in URLs:** Never pass JWTs, session IDs, OTP codes, or sensitive IDs in URL query strings or fragments. Reject requests carrying `?token=`, `?access_token=`, or `?jwt=`. Web clients use `HttpOnly; Secure; SameSite=Strict` cookies; mobile clients use secure native storage + `Authorization: Bearer`.
- **Extensible Tenant RBAC:** Authorize endpoints with granular permissions (`hasAuthority('PERM_...')`), never hardcoded role enums. Enforce anti-privilege-escalation and live `token_version` / device revocation checks on every authenticated request.
- **Immutable Audit & No Hardcoded Secrets:** Every security-sensitive action MUST write to `audit_logs` (protected by DB immutability trigger). Never commit `.env`, `.pem`, `.key`, `.p12`, or fallback runtime passwords.

## 4. Git Branching & Remote Push Discipline (Non-Negotiable)
- **NEVER run `git push` without explicit user confirmation first.** Always verify locally, summarize changes, and ask before pushing.
- **Branching Workflow:** Perform all feature and maintenance work on `dev` (or short-lived branches off `dev`). Never push unreviewed commits directly to `main`.
- **CI Executable Bit:** Whenever adding or updating shell scripts or `mvnw` on Windows, ensure Git tracks mode `100755` (`git update-index --chmod=+x`).

## 5. Living Knowledge & Mandatory Verification
- Before finishing any backend change, run `./mvnw spotless:check checkstyle:check test` (including Testcontainers PostgreSQL integration & security tests).
- Whenever a new architectural pattern, security mitigation, or pitfall is resolved, load and update `.agents/skills/chapafood-security-and-architecture/references/decisions-and-learnings.md` incrementally.
