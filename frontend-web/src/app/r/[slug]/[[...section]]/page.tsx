import { redirect } from "next/navigation";
import {
  CheckCircle2,
  ClipboardList,
  Database,
  Shield,
  Store,
} from "lucide-react";
import { fetchSessionProfile } from "@/lib/server-session";

const SECTION_LABELS: Record<string, { title: string; subtitle: string }> = {
  gerencia: {
    title: "Carátula Gerencial del Restaurante",
    subtitle:
      "Vista exclusiva del Gerente para supervisar el negocio, roles y excepciones críticas.",
  },
  admin: {
    title: "Carátula de Administración",
    subtitle:
      "Control operativo del local, personal asignado y supervisión diaria.",
  },
  caja: {
    title: "Estación de Caja",
    subtitle: "Espacio preparado para turnos de caja, cobros y comprobantes.",
  },
  salon: {
    title: "Estación de Salón",
    subtitle: "Espacio preparado para atención en salón y comandas.",
  },
  panel: {
    title: "Panel del Restaurante",
    subtitle: "Vista personalizada del espacio de trabajo de tu restaurante.",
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

  return (
    <div className="space-y-8">
      <section className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-brand-50 px-3 py-1 text-xs font-semibold text-brand-700">
              <Store className="h-3.5 w-3.5" />
              Entorno personalizado · {session.tenant.slug}
            </span>
            <h2 className="mt-3 text-2xl font-bold text-slate-900">
              {viewInfo.title}
            </h2>
            <p className="mt-1 text-sm text-slate-600">{viewInfo.subtitle}</p>
          </div>

          <div className="rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-xs text-slate-600">
            <div>
              <span className="font-semibold text-slate-800">Usuario:</span>{" "}
              {session.user.email}
            </div>
            <div className="mt-1">
              <span className="font-semibold text-slate-800">Rol activo:</span>{" "}
              {session.user.roleCode}
            </div>
          </div>
        </div>
      </section>

      <section className="grid gap-6 md:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
            <Database className="h-4 w-4 text-brand-600" />
            Aislamiento Multi-Tenant
          </div>
          <p className="mt-3 text-sm text-slate-600">
            Tus operaciones están aisladas en el esquema dedicado{" "}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 text-xs font-semibold text-slate-800">
              {session.tenant.schemaName}
            </code>{" "}
            con Row-Level Security activo en PostgreSQL.
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
            <Shield className="h-4 w-4 text-emerald-600" />
            Seguridad de Navegación
          </div>
          <p className="mt-3 text-sm text-slate-600">
            Autenticación completada con correo + OTP y cookie{" "}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 text-xs font-semibold text-slate-800">
              HttpOnly
            </code>
            . La URL se mantiene limpia sin tokens ni datos sensibles.
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
            <ClipboardList className="h-4 w-4 text-amber-600" />
            Próxima Definición Operativa
          </div>
          <p className="mt-3 text-sm text-slate-600">
            Los módulos de <strong>Salón, Pedidos y Cocina (KDS)</strong> quedan
            listos para definirse según la dinámica específica de tu restaurante
            antes de implementar sus pantallas.
          </p>
        </div>
      </section>

      <section className="rounded-2xl border border-emerald-200 bg-emerald-50/60 p-5 text-sm text-emerald-950">
        <div className="flex items-center gap-2 font-semibold">
          <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          Primera etapa de Frontend Web lista y verificada
        </div>
        <p className="mt-1 text-xs text-emerald-800">
          Carátula inicial, login multi-personal (solo correo y contraseña),
          verificación OTP en dos pasos y redirección personalizada sin exponer
          credenciales en la URL.
        </p>
      </section>
    </div>
  );
}
