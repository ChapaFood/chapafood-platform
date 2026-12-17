"use client";

import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { ArrowLeft, Eye, EyeOff, Lock, Mail, ShieldCheck } from "lucide-react";

interface ChallengeState {
  challengeId: string;
  maskedEmail: string;
  expiresInSeconds: number;
}

export function LoginClient() {
  const router = useRouter();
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
        detail?: string;
      };

      if (!response.ok || !payload.challengeId) {
        setErrorMessage(
          response.status === 429
            ? "Demasiados intentos. Espera un momento antes de volver a intentar."
            : "Credenciales inválidas o cuenta temporalmente bloqueada.",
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
        detail?: string;
      };

      if (!response.ok || !payload.landingPath) {
        setErrorMessage(
          response.status === 429
            ? "Demasiados intentos de verificación. Espera un momento."
            : "El código ingresado es incorrecto o ya expiró.",
        );
        return;
      }

      router.replace(payload.landingPath);
      router.refresh();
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
    <div className="flex min-h-screen flex-col justify-center bg-slate-950 px-4 py-12 text-slate-100">
      <div className="mx-auto w-full max-w-md">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-sm text-slate-400 transition hover:text-white"
        >
          <ArrowLeft className="h-4 w-4" />
          Volver a la carátula
        </Link>

        <div className="mt-6 rounded-2xl border border-slate-800 bg-slate-900/90 p-8 shadow-2xl">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 font-bold text-white">
              CF
            </div>
            <div>
              <h1 className="text-xl font-bold text-white">
                {challenge ? "Verificación de acceso" : "Ingresar a ChapaFood"}
              </h1>
              <p className="text-xs text-slate-400">
                {challenge
                  ? `Código de 6 dígitos enviado a ${challenge.maskedEmail}`
                  : "Ingresa con tu correo y contraseña asignados"}
              </p>
            </div>
          </div>

          {errorMessage && (
            <div
              role="alert"
              className="mt-5 rounded-xl border border-red-500/40 bg-red-500/10 px-4 py-3 text-sm text-red-200"
            >
              {errorMessage}
            </div>
          )}

          {!challenge ? (
            <form onSubmit={handleCredentialsSubmit} className="mt-6 space-y-5">
              <div>
                <label
                  htmlFor="email"
                  className="block text-sm font-medium text-slate-200"
                >
                  Correo electrónico
                </label>
                <div className="relative mt-1.5">
                  <Mail className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
                  <input
                    id="email"
                    name="email"
                    type="email"
                    autoComplete="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="usuario@turestaurante.pe"
                    className="w-full rounded-xl border border-slate-700 bg-slate-950 py-2.5 pl-10 pr-4 text-sm text-white placeholder-slate-500 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/30"
                  />
                </div>
              </div>

              <div>
                <label
                  htmlFor="password"
                  className="block text-sm font-medium text-slate-200"
                >
                  Contraseña
                </label>
                <div className="relative mt-1.5">
                  <Lock className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
                  <input
                    id="password"
                    name="password"
                    type={showPassword ? "text" : "password"}
                    autoComplete="current-password"
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="••••••••••••"
                    className="w-full rounded-xl border border-slate-700 bg-slate-950 py-2.5 pl-10 pr-11 text-sm text-white placeholder-slate-500 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/30"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={
                      showPassword ? "Ocultar contraseña" : "Mostrar contraseña"
                    }
                    className="absolute right-3 top-2.5 text-slate-400 hover:text-white"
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
                className="w-full rounded-xl bg-brand-600 py-3 text-sm font-semibold text-white transition hover:bg-brand-500 disabled:cursor-not-allowed disabled:opacity-60"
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
                    className="block text-sm font-medium text-slate-200"
                  >
                    Código de verificación (6 dígitos)
                  </label>
                  <span className="text-xs font-medium text-amber-400">
                    Expira en {formattedCountdown}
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
                  className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-950 px-4 py-3 text-center text-2xl font-bold tracking-[0.45em] text-white placeholder-slate-600 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/30"
                />
              </div>

              <button
                type="submit"
                disabled={loading || code.length !== 6 || secondsLeft === 0}
                className="w-full rounded-xl bg-brand-600 py-3 text-sm font-semibold text-white transition hover:bg-brand-500 disabled:cursor-not-allowed disabled:opacity-60"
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
                className="w-full rounded-xl border border-slate-700 py-2.5 text-xs font-medium text-slate-300 transition hover:border-slate-500 hover:text-white"
              >
                Usar otro correo o solicitar un nuevo código
              </button>
            </form>
          )}

          <div className="mt-6 flex items-center gap-2 border-t border-slate-800 pt-4 text-xs text-slate-400">
            <ShieldCheck className="h-4 w-4 shrink-0 text-emerald-400" />
            <span>
              Sesión protegida en cookie HttpOnly segura. Ningún token viaja por
              la URL.
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}
