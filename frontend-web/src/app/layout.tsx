import type { Metadata } from "next";
import { Plus_Jakarta_Sans } from "next/font/google";
import "./globals.css";

const jakarta = Plus_Jakarta_Sans({
  subsets: ["latin"],
  variable: "--font-jakarta",
});

export const metadata: Metadata = {
  title: "ChapaFood — Control Gerencial para Restaurantes",
  description:
    "Sistema SaaS multi-tenant de control gerencial, auditoría y operación para restaurantes en Perú.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="es" className={jakarta.variable}>
      <body className="min-h-screen font-sans antialiased selection:bg-brand-100 selection:text-brand-950">
        {children}
      </body>
    </html>
  );
}
