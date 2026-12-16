import type { Metadata } from "next";
import Link from "next/link";

import { RegistrationForm } from "./registration-form";

export const metadata: Metadata = {
  title: "Créer mon compte",
  robots: { index: false, follow: false },
};

export default function RegistrationPage() {
  return (
    <main className="private-shell" id="contenu-principal">
      <section className="private-card auth-card">
        <p className="eyebrow">Espace membre</p>
        <h1>Créer mon compte</h1>
        <p>
          Cette demande crée votre propre fiche minimale. Elle ne rattache aucun autre licencié
          et ne donne pas immédiatement accès aux fonctions sensibles.
        </p>
        <RegistrationForm />
        <p className="auth-secondary"><Link href="/connexion">J’ai déjà un compte</Link></p>
      </section>
    </main>
  );
}
