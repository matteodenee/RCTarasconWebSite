"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";

import { postAuth } from "../../lib/auth-api";

type VerificationState = "checking" | "verified" | "invalid";

export function VerificationPanel() {
  const [state, setState] = useState<VerificationState>("checking");
  const request = useRef<Promise<void> | null>(null);

  useEffect(() => {
    if (!request.current) {
      const token = new URLSearchParams(window.location.hash.slice(1)).get("token");
      window.history.replaceState(null, "", window.location.pathname + window.location.search);
      request.current = token
        ? postAuth("/api/v1/auth/email-verification/confirm", { token })
        : Promise.reject(new Error("Missing token"));
    }
    let active = true;
    request.current
      .then(() => { if (active) setState("verified"); })
      .catch(() => { if (active) setState("invalid"); });
    return () => { active = false; };
  }, []);

  if (state === "checking") {
    return <p role="status">Vérification en cours…</p>;
  }
  if (state === "verified") {
    return (
      <div className="form-feedback success" role="status">
        <h2>Adresse email vérifiée</h2>
        <p>Votre adresse email est vérifiée. Votre fiche reste soumise à la validation du club.</p>
        <Link className="button button-primary" href="/connexion">Continuer</Link>
      </div>
    );
  }
  return (
    <div className="form-feedback error" role="alert">
      <h2>Lien inutilisable</h2>
      <p>Ce lien est incomplet, expiré ou a déjà été utilisé.</p>
    </div>
  );
}
