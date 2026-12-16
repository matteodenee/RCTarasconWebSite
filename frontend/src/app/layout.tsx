import type { Metadata } from "next";
import Link from "next/link";
import type { ReactNode } from "react";

import { getSiteUrl } from "@/lib/site";

import "./globals.css";

export const metadata: Metadata = {
  metadataBase: getSiteUrl(),
  title: {
    default: "RC Tarascon",
    template: "%s | RC Tarascon",
  },
  description:
    "Informations utiles, actualités, équipes, partenaires et espace membre du Rugby Club Tarascon, à Tarascon dans les Bouches-du-Rhône.",
  applicationName: "RC Tarascon",
};

export default function RootLayout({ children }: Readonly<{ children: ReactNode }>) {
  return (
    <html lang="fr">
      <body>
        <a className="skip-link" href="#contenu-principal">
          Aller au contenu principal
        </a>
        <header className="site-header">
          <div className="shell header-inner">
            <Link className="brand" href="/" aria-label="RC Tarascon — accueil">
              <span className="brand-mark" aria-hidden="true">RCT</span>
              <span>Rugby Club Tarascon</span>
            </Link>
            <nav className="site-nav" aria-label="Navigation principale">
              <Link href="/actualites">Actualités</Link>
              <Link href="/equipes">Équipes</Link>
              <Link href="/partenaires">Partenaires</Link>
              <Link className="nav-action" href="/espace-membre">Espace membre</Link>
            </nav>
          </div>
        </header>
        {children}
        <footer className="site-footer">
          <div className="shell footer-inner">
            <p>Rugby Club Tarascon · Code club FFR 5273G</p>
            <p>Tarascon, Bouches-du-Rhône</p>
          </div>
        </footer>
      </body>
    </html>
  );
}
