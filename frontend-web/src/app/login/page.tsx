import { LoginClient } from "@/components/LoginClient";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";

export default async function LoginPage() {
  const session = await fetchSessionProfile();
  const activeSession = session
    ? {
        businessName: session.tenant.businessName,
        fullName: session.user.fullName,
        email: session.user.email,
        roleCode: session.user.roleCode,
        landingPath: resolveLandingPath(
          session.tenant.slug,
          session.user.roleCode,
        ),
      }
    : null;

  return <LoginClient activeSession={activeSession} />;
}
