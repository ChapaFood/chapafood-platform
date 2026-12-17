import { cookies } from "next/headers";
import { cache } from "react";
import {
  ACCESS_TOKEN_COOKIE,
  getBackendBaseUrl,
  type SessionProfile,
  type TenantSummary,
  type UserSummary,
} from "@/lib/backend";

export const fetchSessionProfile = cache(
  async (): Promise<SessionProfile | null> => {
    const cookieStore = await cookies();
    const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
    if (!token) {
      return null;
    }

    const baseUrl = getBackendBaseUrl();
    const headers = {
      Cookie: `${ACCESS_TOKEN_COOKIE}=${token}`,
    };

    try {
      const [tenantRes, userRes] = await Promise.all([
        fetch(`${baseUrl}/api/v1/tenants/current`, {
          headers,
          cache: "no-store",
        }),
        fetch(`${baseUrl}/api/v1/users/me`, {
          headers,
          cache: "no-store",
        }),
      ]);

      if (!tenantRes.ok || !userRes.ok) {
        return null;
      }

      const [tenant, user] = (await Promise.all([
        tenantRes.json(),
        userRes.json(),
      ])) as [TenantSummary, UserSummary];

      return { tenant, user };
    } catch {
      return null;
    }
  },
);
