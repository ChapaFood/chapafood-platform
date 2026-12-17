export const ACCESS_TOKEN_COOKIE = "restosuite_access_token";

export function getBackendBaseUrl(): string {
  return (process.env.BACKEND_API_URL ?? "https://localhost:8443").replace(
    /\/$/,
    "",
  );
}

export interface TenantSummary {
  tenantId: string;
  slug: string;
  businessName: string;
  ruc: string;
  plan: string;
  status: string;
  schemaName: string;
}

export interface UserSummary {
  id: string;
  email: string;
  fullName: string;
  roleCode: string;
  status: string;
  createdAt: string;
}

export interface SessionProfile {
  tenant: TenantSummary;
  user: UserSummary;
}

export function resolveLandingPath(
  tenantSlug: string,
  roleCode: string,
): string {
  switch (roleCode) {
    case "GERENTE":
      return `/r/${tenantSlug}/gerencia`;
    case "ADMINISTRADOR":
      return `/r/${tenantSlug}/admin`;
    case "CAJERO":
      return `/r/${tenantSlug}/caja`;
    case "MOZO":
      return `/r/${tenantSlug}/salon`;
    default:
      return `/r/${tenantSlug}/panel`;
  }
}
