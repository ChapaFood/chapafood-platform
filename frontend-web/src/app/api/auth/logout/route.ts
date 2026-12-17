import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { ACCESS_TOKEN_COOKIE, getBackendBaseUrl } from "@/lib/backend";

export async function POST() {
  const cookieStore = await cookies();
  const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;

  if (token) {
    try {
      await fetch(`${getBackendBaseUrl()}/api/v1/auth/logout`, {
        method: "POST",
        headers: {
          Cookie: `${ACCESS_TOKEN_COOKIE}=${token}`,
        },
        cache: "no-store",
      });
    } catch {
      // Clear local cookie even if backend is temporarily unreachable
    }
  }

  const response = NextResponse.json({ ok: true }, { status: 200 });
  response.cookies.set(ACCESS_TOKEN_COOKIE, "", {
    httpOnly: true,
    secure: true,
    sameSite: "strict",
    path: "/",
    maxAge: 0,
  });
  return response;
}
