"use client";

import Link from "next/link";
import { FormEvent, useEffect, useRef, useState } from "react";

import { postAuth } from "../../lib/auth-api";

type ActivationState = "idle" | "submitting" | "activated" | "error" | "password-mismatch";

export function ActivationForm() {
  const [state, setState] = useState<ActivationState>("idle");
  const [token, setToken] = useState<string | null>(null);
  const capturedToken = useRef<string | null | undefined>(undefined);

  useEffect(() => {
    if (capturedToken.current === undefined) {
      capturedToken.current = new URLSearchParams(window.location.hash.slice(1)).get("token");
    }
    const fragmentToken = capturedToken.current;
    window.history.replaceState(null, "", window.location.pathname + window.location.search);
    queueMicrotask(() => {
      setToken(fragmentToken);
      if (!fragmentToken) setState("error");
    });
  }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) return;
    setState("submitting");
    const data = new FormData(event.currentTarget);
    if (data.get("password") !== data.get("passwordConfirmation")) {
      setState("password-mismatch");
      return;
    }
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
      <label>
        <span>Confirmer le mot de passe</span>
        <input
          name="passwordConfirmation"
          type="password"
          autoComplete="new-password"
          minLength={12}
          maxLength={128}
          required
          disabled={!token}
        />
      </label>
      {state === "error" ? (
        <p className="form-feedback error" role="alert">
          Ce lien d’invitation est incomplet, expiré ou a déjà été utilisé.
        </p>
      ) : null}
      {state === "password-mismatch" ? (
        <p className="form-feedback error" role="alert">Les deux mots de passe ne correspondent pas.</p>
      ) : null}
      <button className="button button-primary" disabled={!token || state === "submitting"} type="submit">
        {state === "submitting" ? "Activation…" : "Activer mon compte"}
      </button>
    </form>
  );
}
