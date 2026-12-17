"use client";

import { FormEvent, useEffect, useState } from "react";
import Link from "next/link";
import { ArrowLeft, ArrowRight, Eye, EyeOff, Lock, Mail } from "lucide-react";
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
    <div className="flex min-h-screen flex-col justify-center bg-cream-50 px-4 py-12 text-stone-900">
      <div className="mx-auto w-full max-w-md">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-sm font-medium text-stone-500 transition hover:text-stone-900"
        >
          <ArrowLeft className="h-4 w-4" />
          Inicio
        </Link>

        <div className="mt-5 rounded-2xl border border-cream-200 bg-white p-8 shadow-xl shadow-stone-900/5">
          {activeSession && !challenge && (
            <div className="mb-6 flex flex-wrap items-center justify-between gap-2 border-b border-cream-200 pb-4">
              <div className="min-w-0">
                <p className="truncate text-sm font-semibold text-stone-900">
                  {activeSession.businessName}
                </p>
                <p className="truncate text-xs text-stone-500">
                  {activeSession.fullName}
                </p>
              </div>
              <div className="flex items-center gap-2">
                <Link
                  href={activeSession.landingPath}
                  className="inline-flex items-center gap-1 rounded-lg bg-stone-900 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-stone-700"
                >
                  Entrar
                  <ArrowRight className="h-3 w-3" />
                </Link>
                <LogoutButton label="Cambiar cuenta" variant="light" />
              </div>
            </div>
          )}

          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-espresso-900 text-sm font-bold text-white">
              CF
            </div>
            <div>
              <h1 className="text-xl font-bold tracking-tight text-stone-900">
                {challenge ? "Código de verificación" : "Ingresar"}
              </h1>
              <p className="text-xs text-stone-500">
                {challenge
                  ? `Enviado a ${challenge.maskedEmail}`
                  : "ChapaFood · Acceso al restaurante"}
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
            <form onSubmit={handleCredentialsSubmit} className="mt-6 space-y-4">
              <div>
                <label
                  htmlFor="email"
                  className="block text-sm font-semibold text-stone-800"
                >
                  Correo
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
                    placeholder="usuario@restaurante.pe"
                    className="w-full rounded-xl border border-stone-300 bg-cream-50/40 py-2.5 pl-10 pr-4 text-sm text-stone-900 placeholder-stone-400 focus:border-brand-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20"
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
                    className="w-full rounded-xl border border-stone-300 bg-cream-50/40 py-2.5 pl-10 pr-11 text-sm text-stone-900 placeholder-stone-400 focus:border-brand-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20"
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
                className="mt-2 w-full rounded-xl bg-brand-600 py-3 text-sm font-semibold text-white transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {loading ? "Validando..." : "Continuar"}
              </button>
            </form>
          ) : (
            <form onSubmit={handleVerifySubmit} className="mt-6 space-y-4">
              <div>
                <div className="flex items-center justify-between text-xs">
                  <label
                    htmlFor="otp-code"
                    className="font-semibold text-stone-800"
                  >
                    Código de 6 dígitos
                  </label>
                  <span className="font-semibold text-brand-700">
                    {formattedCountdown}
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
                  className="mt-2 w-full rounded-xl border border-stone-300 bg-cream-50/50 px-4 py-3 text-center text-2xl font-bold tracking-[0.45em] text-stone-900 placeholder-stone-400 focus:border-brand-600 focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20"
                />
              </div>

              <button
                type="submit"
                disabled={loading || code.length !== 6 || secondsLeft === 0}
                className="w-full rounded-xl bg-brand-600 py-3 text-sm font-semibold text-white transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {loading ? "Verificando..." : "Verificar e ingresar"}
              </button>

              <button
                type="button"
                onClick={() => {
                  setChallenge(null);
                  setCode("");
                  setErrorMessage(null);
                }}
                className="w-full py-2 text-xs font-semibold text-stone-500 transition hover:text-stone-900"
              >
                Usar otro correo
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
