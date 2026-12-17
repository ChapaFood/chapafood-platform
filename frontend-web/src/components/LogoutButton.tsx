"use client";

import { useState } from "react";
import { LogOut } from "lucide-react";

interface LogoutButtonProps {
  label?: string;
  variant?: "header" | "light";
}

export function LogoutButton({
  label = "Cerrar sesión",
  variant = "header",
}: LogoutButtonProps) {
  const [loading, setLoading] = useState(false);

  async function handleLogout() {
    setLoading(true);
    try {
      await fetch("/api/auth/logout", { method: "POST" });
    } finally {
      window.location.assign("/login");
    }
  }

  const styleClass =
    variant === "light"
      ? "inline-flex items-center gap-2 rounded-xl border border-stone-300 bg-white px-4 py-2.5 text-sm font-semibold text-stone-700 transition hover:bg-stone-50 disabled:opacity-60"
      : "inline-flex items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-3.5 py-2 text-xs font-semibold text-white backdrop-blur transition hover:bg-white/20 disabled:opacity-60";

  return (
    <button
      type="button"
      onClick={handleLogout}
      disabled={loading}
      className={styleClass}
    >
      <LogOut className="h-3.5 w-3.5" />
      {loading ? "Saliendo..." : label}
    </button>
  );
}
