"use client";

import { FormEvent, useEffect, useState } from "react";
import Link from "next/link";
import {
  ArrowLeft,
  ArrowRight,
  Eye,
  EyeOff,
  Lock,
  Mail,
  Store,
} from "lucide-react";
import { LogoutButton } from "@/components/LogoutButton";

interface ChallengeState {
  challengeId: string;
  maskedEmail: string;
  expiresInSeconds: number;
}

interface ActiveSessionBanner {
  businessName: string;
  fullName: string;
  email: string;
  roleCode: string;
  landingPath: string;
}

interface LoginClientProps {
  activeSession?: ActiveSessionBanner | null;
}

export function LoginClient({ activeSession = null }: LoginClientProps) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  const [challenge, setChallenge] = useState<ChallengeState | null>(null);
  const [code, setCode] = useState("");
  const [secondsLeft, setSecondsLeft] = useState(0);

  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!challenge || secondsLeft <= 0) {
      return;
    }
    const timer = setInterval(() => {
      setSecondsLeft((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(timer);
  }, [challenge, secondsLeft]);

  async function handleCredentialsSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);
    setLoading(true);

    try {
      const response = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: email.trim(), password }),
      });

      const payload = (await response.json()) as {
        verificationRequired?: boolean;
        challengeId?: string;
        maskedEmail?: string;
        expiresInSeconds?: number;
      };

      if (!response.ok || !payload.challengeId) {
        setErrorMessage(
          response.status === 429
            ? "Demasiados intentos. Espera un momento antes de volver a intentar."
            : "Correo o contraseña incorrectos, o cuenta temporalmente bloqueada.",
        );
        return;
      }

      setChallenge({
        challengeId: payload.challengeId,
        maskedEmail: payload.maskedEmail ?? email.trim(),
        expiresInSeconds: payload.expiresInSeconds ?? 300,
      });
      setSecondsLeft(payload.expiresInSeconds ?? 300);
      setCode("");
    } catch {
      setErrorMessage("Error de red al conectar con el servidor.");
    } finally {
      setLoading(false);
    }
  }

  async function handleVerifySubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!challenge) {
      return;
    }
    setErrorMessage(null);
    setLoading(true);

    try {
      const response = await fetch("/api/auth/verify-code", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          challengeId: challenge.challengeId,
          code: code.trim(),
        }),
      });

      const payload = (await response.json()) as {
        landingPath?: string;
      };

      if (!response.ok || !payload.landingPath) {
        setErrorMessage(
          response.status === 429
            ? "Demasiados intentos de verificación. Espera un momento."
            : "El código ingresado es incorrecto o ya expiró.",
        );
        return;
      }

      window.location.assign(payload.landingPath);
    } catch {
      setErrorMessage("No se pudo verificar el código en este momento.");
    } finally {
      setLoading(false);
    }
  }

  const minutes = Math.floor(secondsLeft / 60);
  const remainingSeconds = secondsLeft % 60;
  const formattedCountdown = `${minutes}:${String(remainingSeconds).padStart(2, "0")}`;

  return (
    <div className="flex min-h-screen flex-col justify-center bg-gradient-to-br from-cream-100 via-cream-50 to-brand-50 px-4 py-12 text-stone-900">
      <div className="mx-auto w-full max-w-md">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-sm font-medium text-stone-600 transition hover:text-stone-900"
        >
          <ArrowLeft className="h-4 w-4" />
          Volver a la carátula
        </Link>

        {activeSession && !challenge && (
          <div className="mt-4 rounded-2xl border border-brand-200 bg-white p-5 shadow-sm">
            <div className="flex items-start gap-3">
              <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-100 text-brand-700">
                <Store className="h-4 w-4" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-xs font-semibold uppercase tracking-wide text-brand-700">
                  Sesión activa
                </p>
                <p className="mt-0.5 truncate text-sm font-bold text-stone-900">
                  {activeSession.businessName}
                </p>
                <p className="truncate text-xs text-stone-600">
                  {activeSession.fullName} · {activeSession.email}
                </p>
              </div>
            </div>
            <div className="mt-4 flex flex-wrap items-center gap-2.5">
              <Link
                href={activeSession.landingPath}
                className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-brand-600 px-3.5 py-2.5 text-xs font-semibold text-white transition hover:bg-brand-700"
              >
                Continuar en este local
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
              <LogoutButton label="Cambiar de cuenta" variant="light" />
            </div>
          </div>
        )}

        <div className="mt-5 rounded-2xl border border-cream-200 bg-white p-8 shadow-xl shadow-stone-900/5">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-espresso-900 font-bold text-white shadow-sm">
              CF
            </div>
            <div>
              <h1 className="text-xl font-bold text-stone-900">
                {challenge ? "Confirma tu identidad" : "Ingresar a ChapaFood"}
              </h1>
              <p className="text-xs text-stone-500">
                {challenge
                  ? `Enviamos un código de 6 dígitos a ${challenge.maskedEmail}`
                  : "Usa el correo y contraseña asignados por tu restaurante"}
              </p>
            </div>
          </div>

          {errorMessage && (
            <div
              role="alert"
              className="mt-5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800"
            >
              {errorMessage}
            </div>
          )}

          {!challenge ? (
            <form onSubmit={handleCredentialsSubmit} className="mt-6 space-y-5">
              <div>
                <label
                  htmlFor="email"
                  className="block text-sm font-semibold text-stone-800"
                >
                  Correo electrónico
                </label>
                <div className="relative mt-1.5">
                  <Mail className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-stone-400" />
                  <input
                    id="email"
                    name="email"
                    type="email"
                    autoComplete="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="usuario@turestaurante.pe"
                    className="w-full rounded-xl border border-stone-300 bg-cream-50/50 py-2.5 pl-10 pr-4 text-sm text-stone-900 placeholder-stone-400 focus:border-brand-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20"
                  />
                </div>
              </div>

              <div>
                <label
                  htmlFor="password"
                  className="block text-sm font-semibold text-stone-800"
                >
                  Contraseña
                </label>
                <div className="relative mt-1.5">
                  <Lock className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-stone-400" />
                  <input
                    id="password"
                    name="password"
                    type={showPassword ? "text" : "password"}
                    autoComplete="current-password"
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="••••••••••••"
                    className="w-full rounded-xl border border-stone-300 bg-cream-50/50 py-2.5 pl-10 pr-11 text-sm text-stone-900 placeholder-stone-400 focus:border-brand-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={
                      showPassword ? "Ocultar contraseña" : "Mostrar contraseña"
                    }
                    className="absolute right-3 top-2.5 text-stone-400 hover:text-stone-700"
                  >
                    {showPassword ? (
                      <EyeOff className="h-4 w-4" />
                    ) : (
                      <Eye className="h-4 w-4" />
                    )}
                  </button>
                </div>
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full rounded-xl bg-brand-600 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {loading ? "Validando acceso..." : "Continuar"}
              </button>
            </form>
          ) : (
            <form onSubmit={handleVerifySubmit} className="mt-6 space-y-5">
              <div>
                <div className="flex items-center justify-between">
                  <label
                    htmlFor="otp-code"
                    className="block text-sm font-semibold text-stone-800"
                  >
                    Código de verificación
                  </label>
                  <span className="text-xs font-semibold text-brand-700">
                    Válido por {formattedCountdown}
                  </span>
                </div>
                <input
                  id="otp-code"
                  name="code"
                  type="text"
                  inputMode="numeric"
                  pattern="\d{6}"
                  maxLength={6}
                  autoComplete="one-time-code"
                  required
                  value={code}
                  onChange={(e) =>
                    setCode(e.target.value.replace(/\D/g, "").slice(0, 6))
                  }
                  placeholder="000000"
                  className="mt-2 w-full rounded-xl border border-stone-300 bg-cream-50/60 px-4 py-3 text-center text-2xl font-bold tracking-[0.45em] text-stone-900 placeholder-stone-400 focus:border-brand-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20"
                />
              </div>

              <button
                type="submit"
                disabled={loading || code.length !== 6 || secondsLeft === 0}
                className="w-full rounded-xl bg-brand-600 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {loading
                  ? "Verificando código..."
                  : "Verificar e ingresar al restaurante"}
              </button>

              <button
                type="button"
                onClick={() => {
                  setChallenge(null);
                  setCode("");
                  setErrorMessage(null);
                }}
                className="w-full rounded-xl border border-stone-300 py-2.5 text-xs font-semibold text-stone-700 transition hover:bg-stone-50"
              >
                Usar otro correo o pedir un nuevo código
              </button>
            </form>
          )}

          <p className="mt-6 border-t border-cream-200 pt-4 text-center text-xs text-stone-500">
            Tu correo te conecta directamente con la vista y permisos de tu
            restaurante.
          </p>
        </div>
      </div>
    </div>
  );
}
