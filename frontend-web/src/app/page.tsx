import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { LogoutButton } from "@/components/LogoutButton";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";

export default async function HomePage() {
  const session = await fetchSessionProfile();
  const activeLanding = session
    ? resolveLandingPath(session.tenant.slug, session.user.roleCode)
    : null;

  return (
    <div className="relative flex min-h-screen flex-col justify-between overflow-hidden bg-espresso-950 text-cream-50">
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -top-40 right-[-10%] h-[34rem] w-[34rem] rounded-full bg-brand-600/20 blur-3xl"
      />

      <header className="relative z-10 mx-auto flex w-full max-w-6xl items-center justify-between px-6 py-6">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 text-sm font-bold tracking-tight text-white shadow-lg shadow-brand-950/60">
            CF
          </div>
          <span className="text-lg font-bold tracking-tight text-white">
            ChapaFood
          </span>
        </div>

        <div className="flex items-center gap-3">
          {activeLanding && session ? (
            <>
              <LogoutButton label="Cambiar cuenta" />
              <Link
                href={activeLanding}
                className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-brand-500"
              >
                {session.tenant.businessName}
                <ArrowRight className="h-4 w-4" />
              </Link>
            </>
          ) : (
            <Link
              href="/login"
              className="inline-flex items-center gap-2 rounded-xl border border-white/15 bg-white/5 px-4 py-2 text-sm font-semibold text-white transition hover:bg-white/10"
            >
              Ingresar
              <ArrowRight className="h-4 w-4" />
            </Link>
          )}
        </div>
      </header>

      <main className="relative z-10 mx-auto w-full max-w-6xl px-6 py-16 md:py-24">
        <div className="max-w-3xl">
          <p className="text-xs font-semibold uppercase tracking-[0.22em] text-brand-500">
            Control gerencial para restaurantes
          </p>

          <h1 className="mt-5 text-4xl font-extrabold leading-[1.08] tracking-tight text-white sm:text-6xl">
            Tu restaurante bajo control, estés o no en el local.
          </h1>

          <p className="mt-6 max-w-xl text-base leading-relaxed text-stone-300 sm:text-lg">
            Supervisa ventas, aprueba excepciones al instante y dirige a tu
            equipo desde un solo acceso.
          </p>

          <div className="mt-10 flex flex-wrap items-center gap-4">
            <Link
              href={activeLanding ?? "/login"}
              className="inline-flex items-center gap-2.5 rounded-xl bg-brand-600 px-7 py-3.5 text-sm font-semibold text-white shadow-xl shadow-brand-950/50 transition hover:bg-brand-500 sm:text-base"
            >
              {activeLanding && session
                ? `Entrar a ${session.tenant.businessName}`
                : "Ingresar a mi restaurante"}
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
        </div>
      </main>

      <footer className="relative z-10 mx-auto w-full max-w-6xl px-6 pb-10">
        <div className="grid gap-6 border-t border-white/10 pt-8 text-sm sm:grid-cols-3">
          <div>
            <p className="font-semibold text-white">01 · Acceso directo</p>
            <p className="mt-1 text-stone-400">
              Cada miembro entra con su correo y clave hacia su local.
            </p>
          </div>
          <div>
            <p className="font-semibold text-white">02 · Roles por área</p>
            <p className="mt-1 text-stone-400">
              Gerencia, administración, caja y salón con accesos propios.
            </p>
          </div>
          <div>
            <p className="font-semibold text-white">03 · Listo para Perú</p>
            <p className="mt-1 text-stone-400">
              Base preparada para SUNAT y cobros interoperables Yape / Plin.
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}
