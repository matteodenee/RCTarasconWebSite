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
          La connexion sera disponible dans le prochain incrément. Vous pouvez déjà créer votre
          compte et vérifier votre adresse email.
        </p>
        <Link className="button button-primary" href="/inscription">Créer mon compte</Link>
        <p className="auth-secondary"><Link href="/">Retour à l’accueil</Link></p>
      </section>
    </main>
  );
}
