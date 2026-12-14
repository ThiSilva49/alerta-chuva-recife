import type { Metadata } from "next";
import { Bricolage_Grotesque, IBM_Plex_Mono, IBM_Plex_Sans } from "next/font/google";
import "./globals.css";

const titulo = Bricolage_Grotesque({ variable: "--font-titulo", subsets: ["latin"], weight: ["600", "700"] });
const texto = IBM_Plex_Sans({ variable: "--font-texto", subsets: ["latin"], weight: ["400", "500", "600"] });
const mono = IBM_Plex_Mono({ variable: "--font-numeros", subsets: ["latin"], weight: ["500", "600", "700"] });

export const metadata: Metadata = {
  title: "Alerta Chuva Recife",
  description: "Risco de alagamento e deslizamento por bairro do Recife, a partir da previsão de chuva e da maré.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="pt-BR" className={`${titulo.variable} ${texto.variable} ${mono.variable} antialiased`}>
      <body>{children}</body>
    </html>
  );
}
