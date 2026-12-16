import type { Metadata } from "next";
import Link from "next/link";
import { LoginPanel } from "./login-panel";

export const metadata: Metadata = {
  title: "Connexion",
  robots: { index: false, follow: false },
};

export default function SignInPage() {
  return (
    <main className="private-shell" id="contenu-principal">
      <section className="private-card">
        <p className="eyebrow">Espace membre</p>
        <h1>Connexion</h1>
        <p>
          Connectez-vous avec votre adresse email vérifiée. Un nouveau profil doit être validé
          par le secrétariat avant tout accès aux fonctionnalités sensibles.
        </p>
        <LoginPanel />
        <p className="auth-secondary"><Link href="/">Retour à l’accueil</Link></p>
      </section>
    </main>
  );
}
