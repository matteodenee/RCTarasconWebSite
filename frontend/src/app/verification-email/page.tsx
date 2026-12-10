import type { Metadata } from "next";

import { VerificationPanel } from "./verification-panel";

export const metadata: Metadata = {
  title: "Vérification de l’email",
  robots: { index: false, follow: false },
};

export default async function VerificationPage({
  searchParams,
}: {
  searchParams: Promise<{ token?: string | string[] }>;
}) {
  const value = (await searchParams).token;
  const token = typeof value === "string" ? value : null;
  return (
    <main className="private-shell">
      <section className="private-card auth-card">
        <p className="eyebrow">Sécurité du compte</p>
        <h1>Vérification de votre email</h1>
        <VerificationPanel token={token} />
      </section>
    </main>
  );
}
