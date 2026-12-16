import type { Metadata } from "next";

import { VerificationPanel } from "./verification-panel";

export const metadata: Metadata = {
  title: "Vérification de l’email",
  robots: { index: false, follow: false },
};

export default function VerificationPage() {
  return (
    <main className="private-shell" id="contenu-principal">
      <section className="private-card auth-card">
        <p className="eyebrow">Sécurité du compte</p>
        <h1>Vérification de votre email</h1>
        <VerificationPanel />
      </section>
    </main>
  );
}
