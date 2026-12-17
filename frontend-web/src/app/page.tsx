import Link from "next/link";
import {
  ArrowRight,
  Building2,
  KeyRound,
  ShieldCheck,
  Sparkles,
  UserCog,
} from "lucide-react";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";

const PILLARS = [
  {
    icon: ShieldCheck,
    title: "Autenticación 2FA y Cookie HttpOnly",
    description:
      "Ingreso con correo, contraseña y código temporal por email. Sin tokens en la URL ni expuestos en el navegador.",
  },
  {
    icon: Building2,
    title: "Aislamiento Estricto por Restaurante",
    description:
      "Cada restaurante opera en su propio schema PostgreSQL protegido con Row-Level Security y auditoría inmutable.",
  },
  {
    icon: UserCog,
    title: "RBAC Adaptable por Local",
    description:
      "Inicia con Gerente, Administrador, Cajero y Mozo; permite crear nuevos roles y permisos granulares sin reescribir seguridad.",
  },
  {
    icon: Sparkles,
    title: "Diseñado para el Perú",
    description:
      "Arquitectura preparada para SUNAT (vía OSE/PSE), cobros QR interoperables Yape/Plin y cumplimiento de la Ley N° 29733.",
  },
];

export default async function HomePage() {
  const session = await fetchSessionProfile();
  const activeLanding = session
    ? resolveLandingPath(session.tenant.slug, session.user.roleCode)
    : null;

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="border-b border-slate-800/80 bg-slate-950/90 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 font-bold text-white shadow-lg shadow-brand-600/30">
              CF
            </div>
            <div>
              <span className="text-lg font-bold tracking-tight text-white">
                ChapaFood
              </span>
              <p className="text-xs text-slate-400">
                Control Gerencial Multi-Tenant · Perú
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            {activeLanding && session ? (
              <Link
                href={activeLanding}
                className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-brand-500"
              >
                Ir a {session.tenant.businessName}
                <ArrowRight className="h-4 w-4" />
              </Link>
            ) : (
              <Link
                href="/login"
                className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-brand-500"
              >
                Ingresar
                <ArrowRight className="h-4 w-4" />
              </Link>
            )}
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-16 md:py-24">
        <section className="max-w-3xl">
          <div className="inline-flex items-center gap-2 rounded-full border border-brand-500/30 bg-brand-500/10 px-3 py-1 text-xs font-medium text-brand-100">
            <KeyRound className="h-3.5 w-3.5 text-brand-500" />
            Acceso seguro multi-personal con verificación en dos pasos
          </div>

          <h1 className="mt-6 text-4xl font-extrabold tracking-tight text-white sm:text-5xl">
            Gobierna tu restaurante en tiempo real, estés o no en el local.
          </h1>

          <p className="mt-5 text-lg leading-relaxed text-slate-300">
            Más que un POS: una plataforma gerencial multi-tenant pensada para
            proteger márgenes, auditar excepciones sensibles y dar acceso simple
            a tu equipo con su correo y contraseña hacia el panel personalizado
            de su restaurante.
          </p>

          <div className="mt-8 flex flex-wrap items-center gap-4">
            <Link
              href={activeLanding ?? "/login"}
              className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-6 py-3.5 text-base font-semibold text-white shadow-lg shadow-brand-600/25 transition hover:bg-brand-500"
            >
              {activeLanding
                ? `Continuar en ${session?.tenant.businessName}`
                : "Ingresar a mi restaurante"}
              <ArrowRight className="h-5 w-5" />
            </Link>
            <span className="text-sm text-slate-400">
              HTTPS obligatorio · Aislamiento Schema + RLS · Auditoría inmutable
            </span>
          </div>
        </section>

        <section className="mt-16 grid gap-5 sm:grid-cols-2">
          {PILLARS.map((pillar) => {
            const Icon = pillar.icon;
            return (
              <div
                key={pillar.title}
                className="rounded-2xl border border-slate-800 bg-slate-900/70 p-6 transition hover:border-slate-700"
              >
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-500/15 text-brand-500">
                  <Icon className="h-5 w-5" />
                </div>
                <h2 className="mt-4 text-base font-semibold text-white">
                  {pillar.title}
                </h2>
                <p className="mt-2 text-sm leading-relaxed text-slate-400">
                  {pillar.description}
                </p>
              </div>
            );
          })}
        </section>
      </main>
    </div>
  );
}
