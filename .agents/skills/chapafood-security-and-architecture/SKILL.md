---
name: chapafood-security-and-architecture
description: >-
  Living engineering playbook, security pentest checklist, and accumulated lessons learned
  for ChapaFood / RestoSuite. Activate before designing new modules, modifying authentication
  or multi-tenancy, running security/pentest checks, or adding lessons learned after completing work.
---

# ChapaFood Security & Architecture Playbook

Use this skill whenever implementing features, hardening authentication, writing Flyway migrations, or auditing security in `SaasMultiRest`.

## Core Checklists

### 1. Adding or Updating Authentication / Endpoints
1. Keep DTO Bean Validation (`@NotBlank`, `@NotNull`, `@AssertTrue`, `@Pattern`) aligned with Springdoc `@Schema` and `docs/api/openapi-v1.yaml`.
2. Protect endpoints with `@PreAuthorize("hasAuthority('PERM_...')")` using `Permission` constants.
3. Verify `TenantResolutionFilter` + `SessionValidationPort` validate `token_version`, user status, role consistency, and fixed device authorization.
4. Ensure sensitive routes reject tokens in URL query parameters (`?token=`, `?access_token=`, `?jwt=`).
5. Never log raw passwords, JWTs, or OTP verification codes in application logs (use Mailpit/SMTP adapter).

### 2. Writing Tenant Flyway Migrations
1. Increment version sequentially under `backend/src/main/resources/db/migration/tenant/`.
2. Include `SELECT set_config('app.current_tenant', '${tenantSchema}', true);` at the top if inserting or updating RLS-protected tables.
3. Enable and force RLS on every new tenant table (`ENABLE ROW LEVEL SECURITY` + `FORCE ROW LEVEL SECURITY`).
4. Verify migrations run cleanly both on fresh tenants (Testcontainers) and existing Docker tenants on startup.

### 3. Security Verification & Pentest Suite
Run full formatting, linting, architecture, multi-tenancy, and pentest verification from `backend/`:
```powershell
.\mvnw.cmd spotless:check checkstyle:check test
```
Verify all security test invariants pass:
- Timing-safe dummy BCrypt and uniform `401` on invalid credentials / locked accounts / unrecognized fixed devices.
- Per-account lockout after consecutive failed password or OTP attempts.
- Single-use, expiring, attempt-limited HMAC-SHA256 OTP challenge flow before issuing any JWT or `HttpOnly` cookie.
- URL query-string token rejection (`400 Bad Request`).
- Cross-tenant JWT/header mismatch rejection (`403 Forbidden`) and PostgreSQL RLS returning 0 rows without matching `app.current_tenant`.

### 4. Incremental Learning Protocol
After each significant milestone or bugfix, append a concise entry to [decisions-and-learnings.md](./references/decisions-and-learnings.md) recording what changed, why, and any regression test added.
