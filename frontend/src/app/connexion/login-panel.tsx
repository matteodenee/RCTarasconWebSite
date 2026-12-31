"use client";

import { useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { AuthApiError, postAuth } from "@/lib/auth-api";

type Account = { accountId: string; email: string; validationStatus: string; roles: string[] };

export function LoginPanel() {
  const [account, setAccount] = useState<Account | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [loadingSession, setLoadingSession] = useState(true);

  useEffect(() => {
    const controller = new AbortController();
    async function restore() {
      try {
        const response = await fetch("/api/v1/auth/me", {
          credentials: "include", cache: "no-store", signal: controller.signal,
        });
        if (response.ok) {
          const current = await response.json() as Account;
          if (!controller.signal.aborted) setAccount(current);
        }
      } catch {
        // A missing session or a temporary network failure leaves the login form available.
      } finally {
        if (!controller.signal.aborted) setLoadingSession(false);
      }
    }
    void restore();
    return () => controller.abort();
  }, []);

  async function login(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    setBusy(true);
    setError("");
    try {
      await postAuth("/api/v1/auth/login", { email: data.get("email"), password: data.get("password") });
      const response = await fetch("/api/v1/auth/me", { credentials: "include", cache: "no-store" });
      if (!response.ok) throw new AuthApiError(response.status);
      setAccount(await response.json() as Account);
      form.reset();
    } catch (failure) {
      setError(failure instanceof AuthApiError && failure.status === 429
        ? "Trop de tentatives. Veuillez patienter une minute avant de réessayer."
        : "Connexion impossible. Vérifiez vos identifiants et la confirmation de votre adresse email, puis réessayez.");
    } finally { setBusy(false); }
  }

  async function logout() {
    setBusy(true);
    setError("");
    try {
      await postAuth("/api/v1/auth/logout", {});
      setAccount(null);
    } catch {
      setError("La déconnexion n’a pas pu être confirmée. Veuillez réessayer.");
    } finally { setBusy(false); }
  }

  if (loadingSession) return <p role="status">Vérification de votre session…</p>;

  return <div>
    {error && <div role="alert" id="login-error" className="form-feedback error">{error}</div>}
    {account ? <section aria-label="Mon compte">
      <p role="status">Vous êtes connecté : {account.email}.</p>
      <p className="account-access">Identifiant de votre compte : {account.accountId}</p>
      {account.roles.includes("DIRECTOR") && <p><Link href="/admin/comptes">Gérer les accès administratifs</Link></p>}
      {account.roles.includes("DIRECTOR") && <p><Link href="/admin/site">Administrer le site public</Link></p>}
      {account.roles.some(role => role === "SECRETARY" || role === "DIRECTOR") && <p><Link href="/admin/membres">Valider les nouveaux membres</Link></p>}
      <p>{account.roles.includes("USER")
        ? "Votre profil est validé. Les autres fonctionnalités de votre espace seront disponibles progressivement."
        : "Votre compte reste limité dans l’attente de validation par le secrétariat. Aucun dossier de licencié n’est accessible."}</p>
      <button type="button" className="button button-primary" disabled={busy} onClick={logout}>Se déconnecter</button>
    </section> : <form className="auth-form" onSubmit={login} aria-describedby={error ? "login-error" : undefined}>
      <label htmlFor="login-email">Adresse email</label>
      <input id="login-email" name="email" type="email" autoComplete="username" maxLength={255} required />
      <label htmlFor="login-password">Mot de passe</label>
      <input id="login-password" name="password" type="password" autoComplete="current-password" maxLength={128} required />
      <button className="button button-primary" disabled={busy} type="submit">{busy ? "Connexion en cours…" : "Se connecter"}</button>
    </form>}
    {!account && <p className="auth-secondary"><Link href="/inscription">Créer un compte</Link></p>}
  </div>;
}
