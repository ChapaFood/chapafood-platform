# ADR-0001: Monolito Modular con Arquitectura Hexagonal y Multi-Tenancy por Schema + RLS

- **Estado:** Aceptado
- **Fecha:** 2026-12-10
- **Contexto del proyecto:** SaaS multi-tenant de control gerencial y operativo para restaurantes en Perú.

## 1. Contexto y problema

El producto busca ofrecer a dueños y gerentes de restaurantes en Perú control operativo en tiempo real (ventas, inventario, aprobaciones remotas de cortesías y anulaciones, facturación electrónica vía OSE/PSE y cobros interoperables BCRP), garantizando:

1. **Aislamiento estricto de datos entre restaurantes (tenants)** sin riesgo de fugas cruzadas (alineado a la Ley N° 29733 de Protección de Datos Personales y Ley N° 30096 de Delitos Informáticos).
2. **Bajo costo operativo inicial** (despliegue simple en Railway, Render o GCP Free Tier sin sobrecosto de Kubernetes ni múltiples clústeres de base de datos).
3. **Evolución ordenada a largo plazo** entre diez bounded contexts definidos (`tenants`, `identidad-usuarios`, `pedidos`, `aprobaciones`, `ventas-caja`, `pagos`, `inventario`, `facturacion`, `reportes`, `notificaciones`) sin caer en un monolito acoplado ("big ball of mud") ni pagar prematuramente la complejidad distribuida de microservicios.
4. **Estándar de seguridad OWASP ASVS Nivel 2** desde el primer commit.

## 2. Decisión

### A. Arquitectura de aplicación: Monolito Modular (Spring Modulith) + Hexagonal/Clean por módulo

- Todo el backend se despliega como una única unidad Java 21 + Spring Boot 3.5+ organizada mediante **Spring Modulith**.
- Cada bounded context vive como un módulo con fronteras verificadas automáticamente en tests (`ApplicationModules.of(...).verify()`).
- Internamente cada módulo sigue **Arquitectura Hexagonal / Clean** (`domain`, `application`, `infrastructure`):
  - `domain`: entidades/modelos de dominio puros, value objects, reglas de negocio y puertos (`in`/`out`), sin dependencias directas de frameworks HTTP/JPA cuando sea práctico.
  - `application`: casos de uso transaccionales, DTOs de comando/consulta y orquestación.
  - `infrastructure`: adaptadores web (controllers REST), persistencia (JPA/Flyway), seguridad, mensajería e integraciones externas (futuros adaptadores OSE/PSE SUNAT en `facturacion` y QR interoperable Yape/Plin en `pagos`).
- Un módulo explícito `shared` (`Type.OPEN`) concentra únicamente capacidades transversales seguras: contexto de tenant, seguridad JWT, auditoría inmutable, rate limiting y manejo estándar de errores (RFC 7807 `ProblemDetail`).

### B. Estrategia de datos: PostgreSQL 16+ con Schema-per-Tenant + `master` + Row-Level Security (RLS)

- Se utiliza **una base de datos PostgreSQL** con:
  - **Schema `master`:** catálogo global de tenants (`tenants`), planes y metadatos de aprovisionamiento.
  - **Un schema por restaurante (`tenant_<slug>`):** tablas operativas y de identidad propias del tenant (`tenant_profiles`, `roles`, `role_permissions`, `users`, `user_devices`, `audit_logs`, y futuros módulos).
- **Resolución de tenant (fail-closed):**
  - En endpoints autenticados, el identificador del tenant se resuelve **exclusivamente** desde los claims verificados del JWT (`tenant_schema`, `tenant_id`), validando coherencia si el request incluye subdominio (`Host`) o cabecera explícita.
  - En login público (`/api/v1/auth/login`), se resuelve por subdominio o `tenantSlug` validado contra `master.tenants` en estado `ACTIVE`.
  - Si no hay tenant válido en contexto para una operación tenant-scoped, la petición se rechaza en lugar de caer a un tenant por defecto.
- **Hibernate 6 Multi-Tenancy:**
  - `CurrentTenantIdentifierResolver` lee el `TenantContext` en `ThreadLocal` (limpiado siempre en bloque `finally` del filtro HTTP).
  - `MultiTenantConnectionProvider` valida el nombre del schema contra una lista blanca estricta (`^(master|tenant_[a-z0-9_]+)$`), ejecuta `SET search_path TO "<schema>"` y establece `set_config('app.current_tenant', '<schema>', false)` al tomar la conexión, y restablece ambos (`RESET search_path`, `set_config('app.current_tenant', '', false)`) al devolverla al pool HikariCP.
- **Defensa en profundidad con Row-Level Security (RLS):**
  - El usuario de aplicación en runtime (`restosuite_app`) es `NOSUPERUSER NOBYPASSRLS`.
  - Todas las tablas dentro de cada schema de tenant tienen `ENABLE ROW LEVEL SECURITY` y `FORCE ROW LEVEL SECURITY` con política `tenant_schema = current_setting('app.current_tenant', true)`.
  - Incluso ante un error de programación o SQL nativo mal parametrizado sin `search_path`, PostgreSQL bloquea lecturas y escrituras cruzadas entre tenants.
- **Migraciones con Flyway:**
  - Dos rutas separadas de migración: `classpath:db/migration/master` (ejecutada al arranque sobre `master`) y `classpath:db/migration/tenant` (ejecutada dinámicamente al registrar un tenant y sincronizada al arranque para todos los tenants activos).

### C. Seguridad y Cumplimiento Peruano desde el Día 1

- **Autenticación OAuth2 Resource Server (JWT RS256) y RBAC extensible:** emisión de tokens firmados con par de claves RSA. Cada restaurante posee sus propias tablas `roles` y `role_permissions` (sembradas con `GERENTE`, `ADMINISTRADOR`, `CAJERO` y `MOZO`, ampliables con nuevos roles por restaurante sin tocar código ni filtros). TTL corto para roles administrativos (`900s`) y perfil diferenciable para terminales fijos (`FIXED_CASHIER`, `FIXED_KDS`) preautorizados por `device_fingerprint`, con validación en vivo de `token_version` para revocación inmediata.
- **Auditoría inmutable:** tabla `audit_logs` protegida mediante trigger PostgreSQL que bloquea `UPDATE` y `DELETE`, registrando actor, rol, acción, recurso, IP, user-agent, dispositivo y timestamp.
- **Rate Limiting:** Bucket4j en endpoints públicos y de autenticación para mitigar fuerza bruta y enumeración.
- **HTTPS obligatorio:** habilitado también en desarrollo local mediante certificados generados con `mkcert` y configurados con Spring SSL Bundles (`PEM`).
- **Cumplimiento normativo peruano (Ley N° 29733 y Ley N° 30096):** minimización de campos personales, registro explícito de consentimiento al alta del titular, trazabilidad de accesos y endpoint base de portabilidad/exportación de datos personales.

## 3. Alternativas evaluadas

1. **Shared Schema con columna `tenant_id` únicamente:** menor complejidad al migrar, pero mayor superficie de riesgo ante un `WHERE` olvidado y peor ergonomía para respaldos o exportación/eliminación aislada por restaurante (Ley N° 29733). Se descartó como estrategia única, aunque conservamos `tenant_schema` + RLS como segunda barrera dentro de cada schema.
2. **Base de datos separada por tenant:** máximo aislamiento físico, pero costo y complejidad operativa prohibitivos para un SaaS en etapa temprana con decenas/cientos de restaurantes en hosting económico.
3. **Microservicios desde el día 1:** introduciría latencia de red, consistencia eventual temprana y sobrecosto de infraestructura/CI innecesarios antes de consolidar el dominio.

## 4. Consecuencias y mitigaciones

- **Positivas:** despliegue único económico, refactorización segura hacia microservicios en el futuro gracias a Spring Modulith, aislamiento demostrable a nivel de aplicación y motor PostgreSQL, cumplimiento sólido desde el commit inicial.
- **Riesgos a vigilar:**
  - Al superar cientos de tenants activos en una sola instancia PostgreSQL, el tiempo de migración Flyway al arranque y el catálogo de metadatos crecerán; se mitigará moviendo la ejecución masiva de migraciones de tenants a un job/CLI controlado y manteniendo un pool HikariCP dimensionado (`max-pool-size` acotado por instancia).
  - La clave RSA de firma JWT en producción debe inyectarse por variables de entorno / gestor de secretos (nunca en el repositorio) y rotarse periódicamente vía JWKS.
