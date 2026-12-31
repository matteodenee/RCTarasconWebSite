import type { Metadata } from "next";
import Link from "next/link";
import { ValidationPanel } from "./validation-panel";

export const metadata: Metadata = { title: "Validation des membres", robots: { index: false, follow: false } };
export default function MembersPage() {
  return <main className="private-shell" id="contenu-principal"><section className="private-card auth-card">
    <h1>Validation des nouveaux membres</h1>
    <p>Vérifiez la demande auprès du club avant de prendre une décision. Aucun rattachement familial n’est créé.</p>
    <ValidationPanel /><p><Link href="/connexion">Mon compte</Link></p>
  </section></main>;
}
