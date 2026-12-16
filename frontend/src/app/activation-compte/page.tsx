import type { Metadata } from "next";

import { ActivationForm } from "./activation-form";

export const metadata: Metadata = {
  title: "Activer mon compte",
  robots: { index: false, follow: false },
};

export default function ActivationPage() {
  return (
    <main className="private-shell" id="contenu-principal">
      <section className="private-card auth-card">
        <p className="eyebrow">Invitation du club</p>
        <h1>Activer mon compte</h1>
        <p>Choisissez votre mot de passe pour terminer l’activation du compte préparé par le club.</p>
        <ActivationForm />
      </section>
    </main>
  );
}
