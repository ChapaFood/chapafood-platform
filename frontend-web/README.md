# Frontend Web — ChapaFood (Next.js App Router + TailwindCSS + PWA)

Aplicación web progresiva (PWA) para **ChapaFood / RestoSuite**, conectada al backend Spring Boot mediante Route Handlers BFF con cookies `HttpOnly; Secure; SameSite=Strict` (cero tokens en `localStorage` ni en URLs).

## Alcance implementado actualmente

- **Carátula inicial (`/`):** portada ejecutiva de ChapaFood con acceso directo a la sesión activa si existe.
- **Login 2FA (`/login`):**
  1. Ingreso simplificado con **solo correo electrónico + contraseña**.
  2. Verificación del código OTP de 6 dígitos enviado al correo.
- **Carátula personalizada del restaurante (`/r/[slug]/*`):** valida sesión en servidor y muestra el espacio aislado del restaurante según el rol (`gerencia`, `admin`, `caja`, `salon`).

## Levantamiento en desarrollo (HTTPS local)

```powershell
cd frontend-web
Copy-Item .env.example .env.local
npm install
npm run dev
```

`npm run dev` ejecuta `scripts/dev-https.mjs`, que:
1. Detecta automáticamente `rootCA.pem` de `mkcert` (`NODE_EXTRA_CA_CERTS`) para que el servidor BFF confíe en `https://localhost:8443`.
2. Levanta Next.js sobre HTTPS confiable en `https://localhost:3000` usando `../infra/certs/localhost.pem`.

## Validación de código y build

```powershell
npm run format:check
npm run lint
npm run build
```
