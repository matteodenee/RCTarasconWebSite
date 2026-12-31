import type { Metadata } from "next";
import Link from "next/link";
import { AccessPanel } from "./access-panel";

export const metadata: Metadata = { title: "Gestion des accès", robots: { index: false, follow: false } };
export default function AccountsPage() {
  return <main className="private-shell" id="contenu-principal"><section className="private-card auth-card">
    <p className="eyebrow">Direction</p><h1>Gestion des accès</h1>
    <p>Attribuez les rôles à des comptes personnels vérifiés. Ces accès sont distincts des fonctions sportives du club.</p>
    <AccessPanel /><p className="auth-secondary"><Link href="/connexion">Mon compte</Link></p>
  </section></main>;
}
