# Frontend Mobile — RestoSuite (Flutter / Dart)

Este directorio alojará los clientes móviles nativos en Flutter:

- **App Dueño / Jefe:** dashboard gerencial, notificaciones push en tiempo real (FCM) y aprobación/rechazo de cortesías, anulaciones y ajustes críticos.
- **App Mesero:** toma de pedidos en salón conectada al backend REST y STOMP/WebSocket.

## Estado actual (Entregable 1)

Andamiaje reservado para el hito móvil, una vez consolidados el backend base y el contrato OpenAPI ([`/docs/api/openapi-v1.yaml`](../docs/api/openapi-v1.yaml)).

## Preparación pendiente antes de compilar Android

1. Instalar **Android SDK Command-line Tools** desde *Android Studio → Settings → SDK Manager → SDK Tools*.
2. Ejecutar `flutter doctor --android-licenses` y aceptar las licencias.
3. Verificar con `flutter doctor` que el toolchain Android quede en verde.
