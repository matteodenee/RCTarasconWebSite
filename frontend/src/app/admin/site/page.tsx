import type { Metadata } from "next";
import Link from "next/link";
import { SiteAdminPanel } from "./site-admin-panel";

export const metadata: Metadata = {
  title: "Administration du site",
  robots: { index: false, follow: false },
};

export default function AdminSitePage() {
  return (
    <main className="private-shell" id="contenu-principal">
      <section className="private-card admin-wide-card">
        <p className="eyebrow">Direction</p>
        <h1>Administration du site public</h1>
        <p>
          Modifiez la présentation du club, publiez des actualités et gérez les partenaires sans
          toucher au code du site.
        </p>
        <SiteAdminPanel />
        <p className="auth-secondary admin-footer-links">
          <Link href="/connexion">Mon compte</Link>
          <span aria-hidden="true"> · </span>
          <Link href="/">Voir le site public</Link>
        </p>
      </section>
    </main>
  );
}
