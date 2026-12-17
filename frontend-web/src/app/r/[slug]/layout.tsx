import { redirect } from "next/navigation";
import { LogoutButton } from "@/components/LogoutButton";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";
import {
  getBusinessMonogram,
  getRoleDisplay,
  getTenantTheme,
} from "@/lib/tenant-theme";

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

  const theme = getTenantTheme(session.tenant.slug);
  const monogram = getBusinessMonogram(session.tenant.businessName);
  const roleInfo = getRoleDisplay(session.user.roleCode);

  return (
    <div className={`min-h-screen text-stone-900 ${theme.pageBgClass}`}>
      <header className={`${theme.headerBgStyle} text-white shadow-md`}>
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-3.5">
            <div
              className={`flex h-11 w-11 items-center justify-center rounded-xl font-bold shadow-inner ${theme.badgeClass}`}
            >
              {monogram}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-base font-bold tracking-tight sm:text-lg">
                  {session.tenant.businessName}
                </h1>
                <span
                  className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${roleInfo.pillClass}`}
                >
                  {roleInfo.label} · {session.user.roleCode}
                </span>
              </div>
              <p className="mt-0.5 text-xs text-white/75">
                RUC {session.tenant.ruc} · Plan {session.tenant.plan} ·{" "}
                {session.user.fullName}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <span className="hidden rounded-full border border-white/15 bg-white/10 px-3 py-1 text-xs font-medium text-white/85 sm:inline-flex">
              Estilo {theme.label}
            </span>
            <LogoutButton />
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-10">{children}</main>
    </div>
  );
}
