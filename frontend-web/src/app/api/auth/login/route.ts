import { NextRequest, NextResponse } from "next/server";
import { getBackendBaseUrl } from "@/lib/backend";

export async function POST(request: NextRequest) {
  try {
    const body = (await request.json()) as {
      email?: string;
      password?: string;
    };

    const backendRes = await fetch(`${getBackendBaseUrl()}/api/v1/auth/login`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Device-Type": "WEB_ADMIN",
        "User-Agent": request.headers.get("user-agent") ?? "ChapaFood-Web",
      },
      body: JSON.stringify({
        email: body.email ?? "",
        password: body.password ?? "",
      }),
      cache: "no-store",
    });

    const text = await backendRes.text();
    const contentType =
      backendRes.headers.get("content-type") ?? "application/json";

    return new NextResponse(text, {
      status: backendRes.status,
      headers: {
        "Content-Type": contentType,
        "Cache-Control": "no-store",
      },
    });
  } catch {
    return NextResponse.json(
      { detail: "No se pudo conectar con el servidor de autenticación." },
      { status: 502 },
    );
  }
}
