import { redirect } from "next/navigation";
import { Building2, ShieldCheck } from "lucide-react";
import { LogoutButton } from "@/components/LogoutButton";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";

export default async function RestaurantShellLayout({
  children,
  params,
}: {
  children: React.ReactNode;
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;
  const session = await fetchSessionProfile();
  if (!session) {
    redirect("/login");
  }

  if (session.tenant.slug !== slug) {
    redirect(resolveLandingPath(session.tenant.slug, session.user.roleCode));
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-slate-950 text-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 text-white">
              <Building2 className="h-5 w-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-base font-bold">
                  {session.tenant.businessName}
                </h1>
                <span className="rounded-md bg-brand-600/20 px-2 py-0.5 text-xs font-semibold text-brand-100">
                  {session.user.roleCode}
                </span>
              </div>
              <p className="text-xs text-slate-400">
                RUC {session.tenant.ruc} · Plan {session.tenant.plan} ·{" "}
                {session.user.fullName}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <span className="hidden items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs font-medium text-emerald-300 sm:inline-flex">
              <ShieldCheck className="h-3.5 w-3.5" />
              Sesión aislada · HttpOnly 2FA
            </span>
            <LogoutButton />
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-10">{children}</main>
    </div>
  );
}
