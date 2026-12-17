# ADR-0002: Estrategia Híbrida Java 21 + Rust para Cargas Intensivas de CPU

- **Estado:** Aceptado (criterio de adopción progresiva)
- **Fecha:** 2026-12-17
- **Contexto del proyecto:** Escalabilidad del SaaS multi-tenant ChapaFood / RestoSuite ante crecimiento de restaurantes concurrentes.

## 1. Contexto y análisis técnico

Se evaluó combinar **Java 21** (núcleo de dominio, seguridad y persistencia multi-tenant) con **Rust** para evitar cuellos de botella cuando decenas o cientos de restaurantes operen simultáneamente sobre el mismo sistema.

### ¿Dónde está realmente el cuello de botella en un SaaS de restaurantes?

1. **Operación transaccional diaria (pedidos, login, aprobaciones, caja):** el 90%+ del tiempo se consume en **I/O de PostgreSQL, índices y latencia de red**, no en CPU del servidor de aplicación. Java 21 (con Virtual Threads cuando se requiera alta concurrencia I/O) maneja miles de peticiones por segundo sin necesidad de Rust.
2. **Cargas intensivas de CPU (*CPU-bound*) que SÍ pueden saturar o causar pausas GC en la JVM bajo múltiples tenants concurrentes:**
   - **Analítica gerencial pesada y cierres/conciliaciones masivas:** cruce teórico vs. físico de recetas/insumos, agregaciones históricas multi-sucursal y exportaciones masivas Excel/CSV/Parquet (ej. con `Polars` / `Apache Arrow` en Rust).
   - **Renderizado masivo de documentos y tickets:** generación concurrente de PDFs de reportes, representaciones impresas de boletas/facturas y compresión/streaming de lotes.
   - **Procesamiento XML / Criptografía por lotes:** si en una etapa futura se internaliza firma XMLDSig UBL 2.1 o validación masiva de comprobantes SUNAT/conciliación bancaria.

## 2. Decisión: Sidecar / Worker Rust desacoplado por Puerto Hexagonal (y NO FFI/JNI en el proceso JVM)

- **Java 21 (Spring Modulith)** conserva la totalidad de la lógica de negocio, aislamiento multi-tenant, RBAC, auditoría inmutable y contratos REST/STOMP.
- Cuando un módulo (`reportes`, `inventario` batch, `facturacion` / renderizado pesado) requiera descarga de CPU:
  1. Se define un **puerto de salida** en Java (Arquitectura Hexagonal) con un adaptador HTTP/gRPC o cola asíncrona hacia un **sidecar / worker en Rust** aislado en su propio contenedor.
  2. **Se descarta FFI/JNI in-process (Project Panama / JNI)** para fases iniciales y medias porque:
     - Un `panic!` o error de memoria nativa en una librería enlazada dentro de la JVM **tumba todo el monolito y corta la operación de todos los restaurantes**.
     - Acopla la compilación cruzada Windows/Linux ARM/x64 dentro del build Maven.
     - Un sidecar Rust ofrece aislamiento total de fallos, métricas independientes, reinicio seguro y escalado horizontal independiente por cola/CPU.

## 3. Regla de activación (evitar sobreingeniería temprana)

- **No** introducir Rust para CRUDs, login, validaciones simples ni consultas SQL estándar (donde PostgreSQL + índices + Redis/caché resuelven 10x más simple).
- **Sí** activar el primer worker Rust en la fase de `reportes` / cálculo de escandallo masivo o generación batch de PDFs cuando los benchmarks con métricas Micrometer muestren saturación real de CPU en la JVM.
