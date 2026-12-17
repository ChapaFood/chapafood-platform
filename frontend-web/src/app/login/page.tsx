import { redirect } from "next/navigation";
import { LoginClient } from "@/components/LoginClient";
import { resolveLandingPath } from "@/lib/backend";
import { fetchSessionProfile } from "@/lib/server-session";

export default async function LoginPage() {
  const session = await fetchSessionProfile();
  if (session) {
    redirect(resolveLandingPath(session.tenant.slug, session.user.roleCode));
  }

  return <LoginClient />;
}
