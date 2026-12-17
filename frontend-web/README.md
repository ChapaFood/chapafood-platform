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

Para equipos con RAM limitada (ej. 8 GB), tras compilar puedes levantar la versión liviana sobre HTTPS con mínimo consumo de memoria y CPU (`~100 MB` vs modo watch):

```powershell
npm run build
npm run start:https
```

Ambos modos detectan automáticamente `rootCA.pem` de `mkcert` (`NODE_EXTRA_CA_CERTS`) y sirven en `https://localhost:3000` usando `../infra/certs/localhost.pem`.

## Validación de código y build

```powershell
npm run format:check
npm run lint
npm run build
```
