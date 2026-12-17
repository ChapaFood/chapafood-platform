import type { MetadataRoute } from "next";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "ChapaFood — Control Gerencial para Restaurantes",
    short_name: "ChapaFood",
    description:
      "Plataforma SaaS multi-tenant de control gerencial y operativo para restaurantes en Perú.",
    start_url: "/",
    display: "standalone",
    background_color: "#0f172a",
    theme_color: "#ea580c",
    lang: "es-PE",
  };
}
