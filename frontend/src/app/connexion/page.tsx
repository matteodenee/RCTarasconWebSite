import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Connexion",
  robots: { index: false, follow: false },
};

export default function SignInPage() {
  return (
    <main className="private-shell">
      <section className="private-card">
        <p className="eyebrow">Espace membre</p>
        <h1>Connexion prochainement disponible</h1>
        <p>
          Le socle sécurisé de l’espace membre est en préparation. Aucun compte n’est encore
          actif sur cette version.
        </p>
        <Link className="button button-primary" href="/">Retour à l’accueil</Link>
      </section>
    </main>
  );
}
