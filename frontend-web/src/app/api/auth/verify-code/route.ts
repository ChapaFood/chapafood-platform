import { NextRequest, NextResponse } from "next/server";
import { getBackendBaseUrl } from "@/lib/backend";

export async function POST(request: NextRequest) {
  try {
    const body = (await request.json()) as {
      challengeId?: string;
      code?: string;
    };

    const backendRes = await fetch(
      `${getBackendBaseUrl()}/api/v1/auth/verify-code`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "X-Auth-Transport": "cookie",
          "User-Agent": request.headers.get("user-agent") ?? "ChapaFood-Web",
        },
        body: JSON.stringify({
          challengeId: body.challengeId ?? "",
          code: body.code ?? "",
        }),
        cache: "no-store",
      },
    );

    const text = await backendRes.text();
    const response = new NextResponse(text, {
      status: backendRes.status,
      headers: {
        "Content-Type":
          backendRes.headers.get("content-type") ?? "application/json",
        "Cache-Control": "no-store",
      },
    });

    const setCookies =
      typeof backendRes.headers.getSetCookie === "function"
        ? backendRes.headers.getSetCookie()
        : [];
    if (setCookies.length > 0) {
      for (const cookieHeader of setCookies) {
        response.headers.append("set-cookie", cookieHeader);
      }
    } else {
      const fallbackCookie = backendRes.headers.get("set-cookie");
      if (fallbackCookie) {
        response.headers.set("set-cookie", fallbackCookie);
      }
    }

    return response;
  } catch {
    return NextResponse.json(
      { detail: "Error al verificar el código con el backend." },
      { status: 502 },
    );
  }
}
