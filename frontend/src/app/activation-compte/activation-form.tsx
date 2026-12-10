"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";

import { postAuth } from "../../lib/auth-api";

type ActivationState = "idle" | "submitting" | "activated" | "error";

export function ActivationForm({ token }: { token: string | null }) {
  const [state, setState] = useState<ActivationState>(token ? "idle" : "error");

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) return;
    setState("submitting");
    const data = new FormData(event.currentTarget);
    try {
      await postAuth("/api/v1/auth/account-activation/confirm", {
        token,
        password: data.get("password"),
      });
      setState("activated");
    } catch {
      setState("error");
    }
  }

  if (state === "activated") {
    return (
      <div className="form-feedback success" role="status">
        <h2>Compte activé</h2>
        <p>Votre compte est activé et votre adresse email est vérifiée.</p>
        <Link className="button button-primary" href="/connexion">Se connecter</Link>
      </div>
    );
  }

  return (
    <form className="auth-form" onSubmit={submit}>
      <label>
        <span>Nouveau mot de passe</span>
        <input
          name="password"
          type="password"
          autoComplete="new-password"
          minLength={12}
          maxLength={128}
          required
          disabled={!token}
        />
        <small>12 caractères minimum.</small>
      </label>
      {state === "error" ? (
        <p className="form-feedback error" role="alert">
          Ce lien d’invitation est incomplet, expiré ou a déjà été utilisé.
        </p>
      ) : null}
      <button className="button button-primary" disabled={!token || state === "submitting"} type="submit">
        {state === "submitting" ? "Activation…" : "Activer mon compte"}
      </button>
    </form>
  );
}
