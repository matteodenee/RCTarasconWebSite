import type { Metadata } from "next";

import { ActivationForm } from "./activation-form";

export const metadata: Metadata = {
  title: "Activer mon compte",
  robots: { index: false, follow: false },
};

export default async function ActivationPage({
  searchParams,
}: {
  searchParams: Promise<{ token?: string | string[] }>;
}) {
  const value = (await searchParams).token;
  const token = typeof value === "string" ? value : null;
  return (
    <main className="private-shell">
      <section className="private-card auth-card">
        <p className="eyebrow">Invitation du club</p>
        <h1>Activer mon compte</h1>
        <p>Choisissez votre mot de passe pour terminer l’activation du compte préparé par le club.</p>
        <ActivationForm token={token} />
      </section>
    </main>
  );
}
