# Frontend Web — RestoSuite (Next.js 14+ App Router + PWA)

Este directorio alojará la aplicación web progresiva (PWA) para:

- **Administración / Gerencia:** control de ventas, aprobaciones remotas, inventario, usuarios y auditoría.
- **Caja (POS Web):** registro de cobros, emisión de comprobantes vía puerto OSE/PSE y cierre de turno.
- **Cocina (KDS):** tablero en tiempo real conectado vía STOMP/WebSocket.

## Estado actual (Entregable 1)

Andamiaje reservado para el siguiente hito. El contrato API inicial ya se encuentra definido en [`/docs/api/openapi-v1.yaml`](../docs/api/openapi-v1.yaml) y servido por el backend en `https://localhost:8443/swagger-ui.html`.

## Stack previsto

- Next.js 14+ (App Router) + TypeScript
- TailwindCSS
- PWA (manifest + service worker instalable en escritorio, iOS y Android)
- ESLint + Prettier
