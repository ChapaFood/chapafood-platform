import { redirect } from "next/navigation";
import {
  Building2,
  ClipboardList,
  ShieldCheck,
  Store,
  UserCheck,
} from "lucide-react";
import { fetchSessionProfile } from "@/lib/server-session";
import { getRoleDisplay, getTenantTheme } from "@/lib/tenant-theme";

const SECTION_LABELS: Record<string, { title: string; subtitle: string }> = {
  gerencia: {
    title: "Panel de Gerencia General",
    subtitle:
      "Vista principal para supervisar el estado del local, su equipo y las futuras aprobaciones.",
  },
  admin: {
    title: "Panel de Administración",
    subtitle:
      "Control operativo diario del restaurante y supervisión del personal asignado.",
  },
  caja: {
    title: "Estación de Caja",
    subtitle: "Espacio preparado para turnos de caja, cobros y comprobantes.",
  },
  salon: {
    title: "Estación de Salón",
    subtitle: "Espacio preparado para atención en mesas y comandas.",
  },
  panel: {
    title: "Panel del Restaurante",
    subtitle: "Espacio de trabajo personalizado según tu rol en el local.",
  },
};

export default async function RestaurantPersonalizedPage({
  params,
}: {
  params: Promise<{ slug: string; section?: string[] }>;
}) {
  const { section } = await params;
  const sectionKey = section?.[0] ?? "panel";
  const viewInfo = SECTION_LABELS[sectionKey] ?? SECTION_LABELS.panel;

  const session = await fetchSessionProfile();
  if (!session) {
    redirect("/login");
  }

  const theme = getTenantTheme(session.tenant.slug);
  const roleInfo = getRoleDisplay(session.user.roleCode);
  const firstName =
    session.user.fullName.split(" ")[0] ?? session.user.fullName;

  return (
    <div className="space-y-8">
      <section className="rounded-2xl border border-stone-200/80 bg-white p-7 shadow-sm sm:p-8">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <span
              className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-semibold ${theme.accentSoftClass} ${theme.accentTextClass}`}
            >
              <Store className="h-3.5 w-3.5" />
              {session.tenant.businessName}
            </span>
            <h2 className="mt-3 text-2xl font-bold tracking-tight text-stone-900">
              Hola, {firstName} — {viewInfo.title}
            </h2>
            <p className="mt-1.5 max-w-2xl text-sm text-stone-600">
              {viewInfo.subtitle}
            </p>
          </div>

          <div
            className={`rounded-xl border px-4 py-3 text-xs ${theme.accentBorderClass} ${theme.accentSoftClass}`}
          >
            <div className="font-semibold text-stone-900">
              {session.user.fullName}
            </div>
            <div className="mt-0.5 text-stone-700">{session.user.email}</div>
            <div className={`mt-1.5 font-semibold ${theme.accentTextClass}`}>
              {roleInfo.label} ({session.user.roleCode})
            </div>
          </div>
        </div>
      </section>

      <section className="grid gap-6 md:grid-cols-3">
        <div className="rounded-2xl border border-stone-200/80 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2.5 text-sm font-bold text-stone-900">
            <div
              className={`flex h-8 w-8 items-center justify-center rounded-lg ${theme.accentSoftClass} ${theme.accentTextClass}`}
            >
              <Building2 className="h-4 w-4" />
            </div>
            Datos del Restaurante
          </div>
          <dl className="mt-4 space-y-2 text-sm">
            <div className="flex justify-between gap-2">
              <dt className="text-stone-500">Razón social</dt>
              <dd className="text-right font-semibold text-stone-900">
                {session.tenant.businessName}
              </dd>
            </div>
            <div className="flex justify-between gap-2">
              <dt className="text-stone-500">RUC</dt>
              <dd className="font-semibold text-stone-900">
                {session.tenant.ruc}
              </dd>
            </div>
            <div className="flex justify-between gap-2">
              <dt className="text-stone-500">Estado</dt>
              <dd className="font-semibold text-emerald-700">
                {session.tenant.status}
              </dd>
            </div>
          </dl>
        </div>

        <div className="rounded-2xl border border-stone-200/80 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2.5 text-sm font-bold text-stone-900">
            <div
              className={`flex h-8 w-8 items-center justify-center rounded-lg ${theme.accentSoftClass} ${theme.accentTextClass}`}
            >
              <UserCheck className="h-4 w-4" />
            </div>
            Equipo y Permisos
          </div>
          <p className="mt-4 text-sm leading-relaxed text-stone-600">
            Ingresaste con el perfil{" "}
            <strong className="text-stone-900">{roleInfo.label}</strong>. Cada
            rol mantiene sus propios accesos dentro de{" "}
            <strong className="text-stone-900">
              {session.tenant.businessName}
            </strong>
            .
          </p>
        </div>

        <div className="rounded-2xl border border-stone-200/80 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2.5 text-sm font-bold text-stone-900">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-amber-100 text-amber-800">
              <ClipboardList className="h-4 w-4" />
            </div>
            Módulos en Definición
          </div>
          <p className="mt-4 text-sm leading-relaxed text-stone-600">
            Los flujos de <strong>Salón, Pedidos y Cocina</strong> se
            habilitarán aquí una vez definamos cómo opera la atención en tu
            restaurante.
          </p>
        </div>
      </section>

      <section
        className={`flex flex-wrap items-center justify-between gap-3 rounded-2xl border px-5 py-4 text-sm ${theme.accentBorderClass} ${theme.accentSoftClass}`}
      >
        <div className="flex items-center gap-2.5 font-medium text-stone-800">
          <ShieldCheck
            className={`h-4 w-4 shrink-0 ${theme.accentTextClass}`}
          />
          <span>
            Estás operando dentro del espacio exclusivo de{" "}
            <strong>{session.tenant.businessName}</strong>.
          </span>
        </div>
        <span className="text-xs font-semibold text-stone-600">
          Plan {session.tenant.plan}
        </span>
      </section>
    </div>
  );
}
