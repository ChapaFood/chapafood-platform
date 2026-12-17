import Link from "next/link";
import {
  ArrowRight,
  BellRing,
  CheckCircle2,
  ClipboardCheck,
  ReceiptText,
  ShieldCheck,
  Store,
  Users,
} from "lucide-react";
import { LogoutButton } from "@/components/LogoutButton";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";

const HIGHLIGHTS = [
  {
    icon: Users,
    title: "Acceso simple para todo tu equipo",
    description:
      "Cada integrante inicia sesión solo con su correo y contraseña y entra directo a las funciones asignadas a su local.",
  },
  {
    icon: ShieldCheck,
    title: "Confirmación por correo en dos pasos",
    description:
      "Cada acceso sensible se valida con un código temporal de 6 dígitos para proteger tu caja y tus reportes.",
  },
  {
    icon: ClipboardCheck,
    title: "Roles a medida de tu restaurante",
    description:
      "Comienza con Gerente, Administrador, Cajero y Mozo, y adapta nuevos roles según cómo trabaje tu salón.",
  },
  {
    icon: ReceiptText,
    title: "Preparado para operar en Perú",
    description:
      "Base lista para integrarse con facturación electrónica SUNAT y cobros interoperables vía Yape y Plin.",
  },
];

export default async function HomePage() {
  const session = await fetchSessionProfile();
  const activeLanding = session
    ? resolveLandingPath(session.tenant.slug, session.user.roleCode)
    : null;

  return (
    <div className="min-h-screen bg-cream-50 text-stone-900">
      <div className="bg-gradient-to-br from-espresso-950 via-espresso-900 to-[#2d1810] text-cream-50">
        <header className="border-b border-white/10">
          <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 font-bold text-white shadow-md shadow-brand-950/50">
                CF
              </div>
              <div>
                <span className="text-lg font-bold tracking-tight text-white">
                  ChapaFood
                </span>
                <p className="text-xs text-stone-300">
                  Control Gerencial para Restaurantes · Perú
                </p>
              </div>
            </div>

            <div className="flex items-center gap-3">
              {activeLanding && session ? (
                <>
                  <LogoutButton label="Cambiar cuenta" />
                  <Link
                    href={activeLanding}
                    className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-brand-500"
                  >
                    Ir a {session.tenant.businessName}
                    <ArrowRight className="h-4 w-4" />
                  </Link>
                </>
              ) : (
                <Link
                  href="/login"
                  className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-brand-500"
                >
                  Ingresar
                  <ArrowRight className="h-4 w-4" />
                </Link>
              )}
            </div>
          </div>
        </header>

        <section className="mx-auto grid max-w-6xl items-center gap-10 px-6 py-14 lg:grid-cols-12 lg:py-20">
          <div className="lg:col-span-7">
            <span className="inline-flex items-center gap-2 rounded-full border border-amber-400/30 bg-amber-500/10 px-3.5 py-1 text-xs font-medium text-amber-200">
              <Store className="h-3.5 w-3.5 text-amber-300" />
              Gestión centralizada para dueños y administradores
            </span>

            <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-white sm:text-5xl">
              Controla tu restaurante desde cualquier lugar, con claridad.
            </h1>

            <p className="mt-5 max-w-xl text-base leading-relaxed text-stone-300 sm:text-lg">
              Supervisa ventas, aprueba cortesías o anulaciones al instante y
              organiza el acceso de tu equipo sin depender de estar presente en
              el local.
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-4">
              <Link
                href={activeLanding ?? "/login"}
                className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-6 py-3.5 text-sm font-semibold text-white shadow-lg shadow-black/30 transition hover:bg-brand-500 sm:text-base"
              >
                {activeLanding && session
                  ? `Continuar en ${session.tenant.businessName}`
                  : "Ingresar a mi restaurante"}
                <ArrowRight className="h-5 w-5" />
              </Link>
              <span className="text-xs text-stone-300 sm:text-sm">
                Acceso por correo y verificación en dos pasos
              </span>
            </div>
          </div>

          <div className="lg:col-span-5">
            <div className="rounded-2xl border border-white/15 bg-white/5 p-6 backdrop-blur-sm">
              <div className="flex items-center justify-between border-b border-white/10 pb-4">
                <div>
                  <p className="text-xs font-medium uppercase tracking-wider text-amber-300">
                    Vista de ejemplo
                  </p>
                  <h2 className="mt-0.5 text-base font-bold text-white">
                    Tablero del Propietario
                  </h2>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/20 px-2.5 py-1 text-xs font-semibold text-emerald-300">
                  <CheckCircle2 className="h-3.5 w-3.5" />
                  Operativo
                </span>
              </div>

              <div className="mt-5 space-y-3">
                <div className="rounded-xl bg-black/25 p-3.5">
                  <div className="flex items-center justify-between text-xs text-stone-300">
                    <span className="inline-flex items-center gap-1.5 font-medium text-white">
                      <BellRing className="h-3.5 w-3.5 text-amber-300" />
                      Aprobación gerencial en tiempo real
                    </span>
                    <span className="text-amber-300">Próximo módulo</span>
                  </div>
                  <p className="mt-1.5 text-xs text-stone-300">
                    Autoriza cortesías, descuentos excepcionales o anulaciones
                    directo desde web o móvil.
                  </p>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div className="rounded-xl bg-black/25 p-3.5">
                    <p className="text-xs text-stone-400">Personal por local</p>
                    <p className="mt-1 text-sm font-semibold text-white">
                      Roles independientes
                    </p>
                  </div>
                  <div className="rounded-xl bg-black/25 p-3.5">
                    <p className="text-xs text-stone-400">Control de caja</p>
                    <p className="mt-1 text-sm font-semibold text-white">
                      Bitácora auditable
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>
      </div>

      <main className="mx-auto max-w-6xl px-6 py-14">
        <div className="mb-8 max-w-2xl">
          <h2 className="text-2xl font-bold text-stone-900">
            Orden operativo desde el primer día
          </h2>
          <p className="mt-1 text-sm text-stone-600">
            Diseñado para cadenas independientes o locales únicos que necesitan
            control real sobre sus operaciones y márgenes.
          </p>
        </div>

        <section className="grid gap-5 sm:grid-cols-2">
          {HIGHLIGHTS.map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.title}
                className="rounded-2xl border border-cream-200 bg-white p-6 shadow-sm transition hover:border-brand-200"
              >
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-100 text-brand-700">
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="mt-4 text-base font-bold text-stone-900">
                  {item.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-stone-600">
                  {item.description}
                </p>
              </div>
            );
          })}
        </section>
      </main>
    </div>
  );
}
