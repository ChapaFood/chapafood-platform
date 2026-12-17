# RestoSuite — Plataforma SaaS Multi-Tenant de Control Gerencial para Restaurantes (Perú)

Sistema de control gerencial y operativo multi-tenant orientado a restaurantes en Perú. A diferencia de un POS tradicional, **RestoSuite** prioriza el gobierno remoto en tiempo real para el dueño/gerente (ventas, inventario, auditoría y aprobación de excepciones como cortesías o anulaciones desde web y móvil, esté o no presente en el local).

---

## Arquitectura y Estructura del Monorepo

```text
/backend               → Monolito Modular (Java 21 + Spring Boot 3.5 + Spring Modulith + Hexagonal)
/frontend-web          → Next.js 14+ (App Router + TailwindCSS + PWA) [reservado para siguiente hito]
/frontend-mobile       → Flutter (Dart) + FCM para Dueño y Mesero [reservado para siguiente hito]
/docs
  /adr                 → Architecture Decision Records (ADR-0001)
  /api                 → Contratos OpenAPI 3 (API-first)
/infra
  docker-compose.yml       → PostgreSQL 16 + Mailpit + Backend HTTPS (hardened)
  docker-compose.db-ui.yml → pgAdmin 4 web visual solo para entorno local
  docker-compose.prod.yml  → Override de producción (cierra Swagger, Mailpit y puertos DB)
  /certs                   → Certificados HTTPS locales generados con mkcert (gitignored)
  /postgres/init           → Inicialización de rol no-superusuario para enforcing real de RLS
  /pgadmin                 → Pre-registro seguro de servidor PostgreSQL (sin contraseñas)
  /github-workflows        → Pipeline CI base (copiar a .github/workflows/ al activar en GitHub)
```

### Documentación de referencia
* [ADR-0001: Monolito Modular + Schema-per-Tenant + RLS](docs/adr/ADR-0001-modular-monolith-and-schema-per-tenant.md)
* [Contrato OpenAPI v1](docs/api/openapi-v1.yaml)

### Módulos (Bounded Contexts)
* Implementados en este entregable: `shared`, `tenants`, `identidad-usuarios` (registro de tenant + aprovisionamiento dinámico de schema + login JWT RS256 + RBAC + auditoría inmutable).
* Fronteras y puertos preparados para iteración incremental: `facturacion` (`ElectronicInvoicingPort` para OSE/PSE SUNAT), `pagos` (`InteroperableQrPaymentPort` para QR BCRP Yape/Plin), `pedidos`, `aprobaciones`, `ventas-caja`, `inventario`, `reportes`, `notificaciones`.

---

## Seguridad y Cumplimiento Normativo Peruano

* **OWASP ASVS Nivel 2 (base):** HTTPS obligatorio incluso en desarrollo local (`mkcert` + Spring SSL Bundle PEM), JWT RS256 vía OAuth2 Resource Server, contraseñas con BCrypt (coste 12), rate limiting con Bucket4j en endpoints públicos/auth, cabeceras de seguridad (HSTS, `X-Frame-Options: DENY`, `nosniff`) y manejo de errores RFC 7807 sin fuga de trazas.
* **Aislamiento estricto multi-tenant:** cada restaurante vive en su propio schema (`tenant_<slug>`) más el catálogo global `master`. El rol de aplicación `restosuite_app` es `NOSUPERUSER NOBYPASSRLS` y todas las tablas de tenant aplican `ENABLE + FORCE ROW LEVEL SECURITY` con `app.current_tenant`.
* **RBAC adaptable por tenant y sesiones diferenciadas:** cada restaurante inicia con 4 roles base en su schema (`GERENTE`, `ADMINISTRADOR`, `CAJERO`, `MOZO`) más catálogo de permisos granulares (`PERM_*`), ampliable dinámicamente con roles personalizados desde `/api/v1/roles`. TTL corto (`900s`) para roles administrativos, sesiones operativas (`3600s`) y terminales fijos preautorizados (`43200s`) con validación en vivo de `token_version` y dispositivo activo.
* **Auditoría inmutable:** `audit_logs` protegida con trigger PostgreSQL que impide `UPDATE` y `DELETE`.
* **Ley N° 29733 y Ley N° 30096:** consentimiento explícito obligatorio al registrar tenants/usuarios, minimización de datos, trazabilidad de accesos y endpoint `/api/v1/users/me/privacy-export`.
* **Nota sobre uso futuro de IA con datos personales:** cualquier dato personal de clientes o empleados que eventualmente se procese mediante servicios de IA de terceros requerirá una **cláusula de autorización explícita** en los Términos de Servicio aceptados por el tenant y su titular, conforme a la Ley N° 29733 y su Reglamento.

---

## Requisitos del entorno local

* **Java 21 LTS** + **Maven** (o usar `./mvnw` / `mvnw.cmd`)
* **Docker Desktop** encendido (motor Linux / WSL 2 activo)
* **`mkcert`** (`winget install FiloSottile.mkcert`) para certificados HTTPS locales confiables

---

## Levantamiento rápido con Docker Compose (HTTPS local)

### 1. Generar certificados TLS locales (una sola vez por equipo)

Desde PowerShell en la raíz del proyecto:

```powershell
.\infra\certs\generate-local-certs.ps1
```

Esto crea `infra/certs/localhost.pem` y `infra/certs/localhost-key.pem` (ignorados por Git).

### 2. Preparar variables de entorno (obligatorio en local)

```powershell
Copy-Item .\infra\.env.example .\infra\.env
```

Edita `infra/.env` y define tus contraseñas locales en `POSTGRES_PASSWORD` y `DB_APP_PASSWORD` (archivo ignorado por Git).

### 3. Levantar PostgreSQL 16 + Backend HTTPS (y pgAdmin 4 opcional solo en local)

```powershell
# Levantamiento base (sin visor web de BD):
docker compose -f .\infra\docker-compose.yml up --build -d

# Con pgAdmin 4 en local (árbol de schemas/tablas/triggers + diagrama ERD en cajas):
docker compose -f .\infra\docker-compose.yml -f .\infra\docker-compose.db-ui.yml up --build -d
```

Servicios disponibles:
* **Backend API (HTTPS):** `https://localhost:8443`
* **Swagger UI (OpenAPI 3):** `https://localhost:8443/swagger-ui.html`
* **Health Check:** `https://localhost:8443/actuator/health`
* **pgAdmin 4 (visor web de PostgreSQL solo en local):** `http://localhost:5050` (solo se levanta si incluyes `-f .\infra\docker-compose.db-ui.yml`; ingresa con `PGADMIN_DEFAULT_EMAIL` y `PGADMIN_DEFAULT_PASSWORD` de `infra/.env`, y luego la clave de `postgres` al abrir `RestoSuite PostgreSQL (Local)`)
* **Mailpit (bandeja local de códigos OTP 2FA):** `http://localhost:8025` (recibe los correos enviados por `/api/v1/auth/login` en local)
* **PostgreSQL directo (ej. desde DBeaver / IntelliJ IDEA Database):** `localhost:5432` / BD `restosuite`

> **Despliegue en staging / producción:** combina `-f .\infra\docker-compose.yml -f .\infra\docker-compose.prod.yml` (nunca incluyas `docker-compose.db-ui.yml` fuera de desarrollo local).

---

## Ejecución de pruebas y linters (Backend)

Con **Docker Desktop encendido** (requerido por Testcontainers para PostgreSQL 16 real):

```powershell
cd backend
.\mvnw.cmd spotless:check checkstyle:check test
```

Las pruebas verifican:
1. Fronteras modulares sin ciclos (`ModulithArchitectureTest`).
2. Validación de RUC SUNAT y nombres de schema seguros.
3. Aislamiento completo entre 2 tenants de prueba, login por correo + OTP 2FA sin `tenantSlug` manual, RBAC extensible, `deviceFingerprint`, exportación Ley 29733, bloqueo real por Row-Level Security en PostgreSQL e inmutabilidad de `audit_logs` (`MultiTenantIsolationIntegrationTest`).
4. Batería automatizada de pentesting sobre el login: brute-force lockout, agotamiento y replay de OTP, anti-oráculo, bloqueo de tokens en URL (`?token=`), cookies `HttpOnly; Secure; SameSite=Strict`, SQLi fuzzing y rate limiting (`LoginSecurityPentestTest`).

---

## Estándares de desarrollo y memoria viva

* **Reglas intrínsecas y Skill vivo del proyecto:** [AGENTS.md](AGENTS.md) y [`.agents/skills/chapafood-security-and-architecture/`](.agents/skills/chapafood-security-and-architecture/SKILL.md) mantienen las buenas prácticas obligatorias y el registro acumulativo de mejoras arquitectónicas y de seguridad.

* **Código en inglés** (clases, métodos, variables) manteniendo términos propios del dominio peruano (`boleta`, `cortesía`, `ruc`) cuando aporten claridad.
* **Conventional Commits** (`feat:`, `fix:`, `chore:`, `docs:`, `test:`).
* **Trunk-based development** sobre `main` con *feature flags* para entregas incrementales.
* El pipeline CI activo de GitHub Actions está en `.github/workflows/ci.yml` (y su plantilla original en `infra/github-workflows/ci.yml`).
