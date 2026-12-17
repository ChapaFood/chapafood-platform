import { redirect } from "next/navigation";
import { Building2, Shield, UserCheck } from "lucide-react";
import { fetchSessionProfile } from "@/lib/server-session";
import { getRoleDisplay, getTenantTheme } from "@/lib/tenant-theme";

const SECTION_LABELS: Record<string, string> = {
  gerencia: "Gerencia General",
  admin: "Administración",
  caja: "Caja",
  salon: "Salón",
  panel: "Panel Principal",
};

export default async function RestaurantPersonalizedPage({
  params,
}: {
  params: Promise<{ slug: string; section?: string[] }>;
}) {
  const { section } = await params;
  const sectionKey = section?.[0] ?? "panel";
  const areaTitle = SECTION_LABELS[sectionKey] ?? SECTION_LABELS.panel;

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
      <section className="flex flex-wrap items-end justify-between gap-4 border-b border-stone-200/80 pb-6">
        <div>
          <p
            className={`text-xs font-semibold uppercase tracking-[0.18em] ${theme.accentTextClass}`}
          >
            {areaTitle}
          </p>
          <h2 className="mt-1.5 text-3xl font-extrabold tracking-tight text-stone-900">
            Hola, {firstName}
          </h2>
        </div>

        <div className="flex items-center gap-3 text-sm text-stone-600">
          <span>Plan {session.tenant.plan}</span>
          <span>·</span>
          <span className="font-semibold text-emerald-700">
            {session.tenant.status}
          </span>
        </div>
      </section>

      <section className="grid gap-5 md:grid-cols-3">
        <div className="overflow-hidden rounded-2xl border border-stone-200/80 bg-white shadow-sm">
          <div className={`h-1.5 w-full ${theme.accentBgClass}`} />
          <div className="p-6">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-stone-400">
              <Building2 className="h-4 w-4" />
              Restaurante
            </div>
            <p className="mt-3 text-lg font-bold text-stone-900">
              {session.tenant.businessName}
            </p>
            <p className="mt-1 text-sm text-stone-500">
              RUC {session.tenant.ruc}
            </p>
          </div>
        </div>

        <div className="overflow-hidden rounded-2xl border border-stone-200/80 bg-white shadow-sm">
          <div className={`h-1.5 w-full ${theme.accentBgClass}`} />
          <div className="p-6">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-stone-400">
              <UserCheck className="h-4 w-4" />
              Usuario
            </div>
            <p className="mt-3 text-lg font-bold text-stone-900">
              {session.user.fullName}
            </p>
            <p className="mt-1 text-sm text-stone-500">{session.user.email}</p>
          </div>
        </div>

        <div className="overflow-hidden rounded-2xl border border-stone-200/80 bg-white shadow-sm">
          <div className={`h-1.5 w-full ${theme.accentBgClass}`} />
          <div className="p-6">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-stone-400">
              <Shield className="h-4 w-4" />
              Perfil activo
            </div>
            <p className="mt-3 text-lg font-bold text-stone-900">
              {roleInfo.label}
            </p>
            <p className="mt-1 text-sm text-stone-500">
              Código {session.user.roleCode}
            </p>
          </div>
        </div>
      </section>
    </div>
  );
}
