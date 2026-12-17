export interface RestaurantTheme {
  id: string;
  label: string;
  pageBgClass: string;
  headerBgStyle: string;
  badgeClass: string;
  accentBgClass: string;
  accentSoftClass: string;
  accentTextClass: string;
  accentBorderClass: string;
}

const THEMES: Record<string, RestaurantTheme> = {
  pacifico: {
    id: "pacifico",
    label: "Mar & Pacífico",
    pageBgClass: "bg-[#f3f7fa]",
    headerBgStyle: "bg-gradient-to-r from-[#0b2239] via-[#103252] to-[#15456c]",
    badgeClass: "bg-[#0284c7] text-white",
    accentBgClass: "bg-[#0369a1]",
    accentSoftClass: "bg-[#e0f2fe]",
    accentTextClass: "text-[#075985]",
    accentBorderClass: "border-[#bae6fd]",
  },
  brasa: {
    id: "brasa",
    label: "Brasa & Terracota",
    pageBgClass: "bg-[#fdf8f3]",
    headerBgStyle: "bg-gradient-to-r from-[#26120c] via-[#3c1b11] to-[#562616]",
    badgeClass: "bg-[#c2410c] text-white",
    accentBgClass: "bg-[#b83b1d]",
    accentSoftClass: "bg-[#ffedd5]",
    accentTextClass: "text-[#9a3412]",
    accentBorderClass: "border-[#fed7aa]",
  },
  olivo: {
    id: "olivo",
    label: "Olivo & Mercado",
    pageBgClass: "bg-[#f4f8f5]",
    headerBgStyle: "bg-gradient-to-r from-[#102920] via-[#173b2e] to-[#1f4e3d]",
    badgeClass: "bg-[#15803d] text-white",
    accentBgClass: "bg-[#166534]",
    accentSoftClass: "bg-[#dcfce7]",
    accentTextClass: "text-[#166534]",
    accentBorderClass: "border-[#bbf7d0]",
  },
  borgona: {
    id: "borgona",
    label: "Bistró Borgoña",
    pageBgClass: "bg-[#faf5f7]",
    headerBgStyle: "bg-gradient-to-r from-[#2e101c] via-[#45172a] to-[#5e2038]",
    badgeClass: "bg-[#9f1239] text-white",
    accentBgClass: "bg-[#881337]",
    accentSoftClass: "bg-[#ffe4e6]",
    accentTextClass: "text-[#9f1239]",
    accentBorderClass: "border-[#fecdd3]",
  },
};

const PALETTE_LIST = [
  THEMES.pacifico,
  THEMES.brasa,
  THEMES.olivo,
  THEMES.borgona,
];

export function getTenantTheme(slug: string): RestaurantTheme {
  const normalized = slug.toLowerCase();
  if (
    normalized.includes("puerto") ||
    normalized.includes("mar") ||
    normalized.includes("ceviche")
  ) {
    return THEMES.pacifico;
  }
  if (
    normalized.includes("pepe") ||
    normalized.includes("polleria") ||
    normalized.includes("brasa") ||
    normalized.includes("fuego")
  ) {
    return THEMES.brasa;
  }
  if (
    normalized.includes("verde") ||
    normalized.includes("huerto") ||
    normalized.includes("selva")
  ) {
    return THEMES.olivo;
  }

  let hash = 0;
  for (let i = 0; i < normalized.length; i++) {
    hash = (hash * 31 + normalized.charCodeAt(i)) >>> 0;
  }
  return PALETTE_LIST[hash % PALETTE_LIST.length];
}

export function getBusinessMonogram(businessName: string): string {
  const ignored = new Set([
    "s.a.c.",
    "sac",
    "e.i.r.l.",
    "eirl",
    "s.a.",
    "sa",
    "s.r.l.",
    "srl",
    "de",
    "del",
    "la",
    "el",
    "los",
    "las",
  ]);
  const words = businessName
    .split(/\s+/)
    .map((w) => w.trim())
    .filter((w) => w.length > 0 && !ignored.has(w.toLowerCase()));

  if (words.length >= 2) {
    return `${words[0][0]}${words[1][0]}`.toUpperCase();
  }
  if (words.length === 1) {
    return words[0].slice(0, 2).toUpperCase();
  }
  return "CF";
}

export function getRoleDisplay(roleCode: string): {
  label: string;
  pillClass: string;
} {
  switch (roleCode) {
    case "GERENTE":
      return {
        label: "Gerencia General",
        pillClass: "bg-amber-400/20 text-amber-100 border border-amber-300/30",
      };
    case "ADMINISTRADOR":
      return {
        label: "Administración",
        pillClass: "bg-sky-400/20 text-sky-100 border border-sky-300/30",
      };
    case "CAJERO":
      return {
        label: "Caja",
        pillClass:
          "bg-emerald-400/20 text-emerald-100 border border-emerald-300/30",
      };
    case "MOZO":
      return {
        label: "Salón",
        pillClass: "bg-white/15 text-white border border-white/25",
      };
    default:
      return {
        label: roleCode,
        pillClass: "bg-white/15 text-white border border-white/25",
      };
  }
}
