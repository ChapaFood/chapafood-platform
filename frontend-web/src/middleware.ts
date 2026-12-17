import { NextRequest, NextResponse } from "next/server";
import { ACCESS_TOKEN_COOKIE } from "@/lib/backend";

const FORBIDDEN_QUERY_PARAMS = ["token", "access_token", "jwt", "bearer"];

export function middleware(request: NextRequest) {
  const { pathname, searchParams } = request.nextUrl;

  for (const key of searchParams.keys()) {
    if (FORBIDDEN_QUERY_PARAMS.includes(key.toLowerCase())) {
      if (pathname.startsWith("/api/")) {
        return NextResponse.json(
          { detail: "Tokens must never be passed in URL query parameters." },
          { status: 400 },
        );
      }
      const cleanUrl = request.nextUrl.clone();
      FORBIDDEN_QUERY_PARAMS.forEach((param) =>
        cleanUrl.searchParams.delete(param),
      );
      return NextResponse.redirect(cleanUrl);
    }
  }

  if (pathname.startsWith("/r/")) {
    const token = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
    if (!token) {
      const loginUrl = request.nextUrl.clone();
      loginUrl.pathname = "/login";
      loginUrl.search = "";
      return NextResponse.redirect(loginUrl);
    }
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/((?!_next/static|_next/image|favicon.ico).*)"],
};
