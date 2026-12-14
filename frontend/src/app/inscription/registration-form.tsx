"use client";

import { FormEvent, useState } from "react";

import { AuthApiError, postAuth } from "../../lib/auth-api";

type SubmissionState = "idle" | "submitting" | "accepted" | "error" | "password-mismatch";

export function RegistrationForm() {
  const [state, setState] = useState<SubmissionState>("idle");

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setState("submitting");
    const data = new FormData(event.currentTarget);
    if (data.get("password") !== data.get("passwordConfirmation")) {
      setState("password-mismatch");
      return;
    }
    try {
      await postAuth("/api/v1/auth/register", {
        firstName: data.get("firstName"),
        lastName: data.get("lastName"),
        birthDate: data.get("birthDate"),
        email: data.get("email"),
        password: data.get("password"),
      });
      setState("accepted");
    } catch (error) {
      if (error instanceof AuthApiError) {
        setState("error");
        return;
      }
      setState("error");
    }
  }

  if (state === "accepted") {
    return (
      <div className="form-feedback success" role="status">
        <h2>Demande reçue</h2>
        <p>
          Si la demande peut être traitée automatiquement, vous recevrez un lien de
          vérification. Sinon, contactez le secrétariat sans recréer de compte.
        </p>
      </div>
    );
  }

  return (
    <form className="auth-form" onSubmit={submit}>
      <div className="field-grid">
        <label>
          <span>Prénom</span>
          <input name="firstName" autoComplete="given-name" maxLength={100} required />
        </label>
        <label>
          <span>Nom</span>
          <input name="lastName" autoComplete="family-name" maxLength={100} required />
        </label>
      </div>
      <label>
        <span>Date de naissance</span>
        <input name="birthDate" type="date" autoComplete="bday" required />
      </label>
      <label>
        <span>Adresse email</span>
        <input name="email" type="email" autoComplete="email" maxLength={255} required />
      </label>
      <label>
        <span>Mot de passe</span>
        <input
          name="password"
          type="password"
          autoComplete="new-password"
          minLength={12}
          maxLength={128}
          required
        />
        <small>12 caractères minimum. N’utilisez pas un mot de passe déjà employé ailleurs.</small>
      </label>
      <label>
        <span>Confirmer le mot de passe</span>
        <input name="passwordConfirmation" type="password" autoComplete="new-password"
          minLength={12} maxLength={128} required />
      </label>
      {state === "password-mismatch" ? (
        <p className="form-feedback error" role="alert">Les deux mots de passe ne correspondent pas.</p>
      ) : null}
      {state === "error" ? (
        <p className="form-feedback error" role="alert">
          La demande n’a pas pu être envoyée. Vérifiez les informations puis réessayez.
        </p>
      ) : null}
      <button className="button button-primary" disabled={state === "submitting"} type="submit">
        {state === "submitting" ? "Envoi…" : "Créer mon compte"}
      </button>
    </form>
  );
}
