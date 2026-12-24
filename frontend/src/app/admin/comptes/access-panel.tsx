"use client";

import Link from "next/link";
import { useEffect, useRef, useState, type FormEvent } from "react";
import { AuthApiError } from "@/lib/auth-api";

type AccountAccess = { accountId: string; email: string; enabled: boolean; eligible: boolean; roles: string[] };
type Action = "roles" | "disable";
const labels: Record<string, string> = { SECRETARY: "Secrétaire", DIRECTOR: "Directeur" };

export function AccessPanel() {
  const [allowed, setAllowed] = useState<boolean | null>(null);
  const [target, setTarget] = useState<AccountAccess | null>(null);
  const [roles, setRoles] = useState<string[]>([]);
  const [action, setAction] = useState<Action | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const confirmation = useRef<HTMLHeadingElement>(null);
  const result = useRef<HTMLDivElement>(null);
  const search = useRef<HTMLInputElement>(null);
  const restoreSearchFocus = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    void fetch("/api/v1/auth/me", { credentials: "include", cache: "no-store", signal: controller.signal })
      .then(async response => response.ok && (await response.json()).roles.includes("DIRECTOR"))
      .then(value => { if (!controller.signal.aborted) setAllowed(Boolean(value)); })
      .catch(() => { if (!controller.signal.aborted) setAllowed(false); });
    return () => controller.abort();
  }, []);
  useEffect(() => {
    if (action) confirmation.current?.focus();
    else if (restoreSearchFocus.current) {
      search.current?.focus();
      restoreSearchFocus.current = false;
    }
  }, [action]);
  useEffect(() => { if (error || message) result.current?.focus(); }, [error, message]);

  function failure(error: unknown) {
    if (error instanceof AuthApiError) {
      if (error.status === 401) { setAllowed(false); return "Session expirée. Reconnectez-vous."; }
      if (error.status === 403) return "Action refusée : vérifiez vos droits et votre mot de passe, puis rechargez le compte.";
      if (error.status === 404) return "Compte introuvable. Vérifiez son identifiant.";
      if (error.status === 409) return "Modification refusée : le compte doit être éligible et le dernier directeur actif doit être conservé.";
      if (error.status === 429) return "Trop de tentatives. Patientez une minute avant de réessayer.";
    }
    return "Résultat non confirmé. Rechargez le compte pour vérifier ses accès avant de réessayer.";
  }

  async function lookup(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const id = String(new FormData(event.currentTarget).get("accountId")).trim();
    setTarget(null); setAction(null); setError(""); setMessage("");
    if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)) {
      setError("Saisissez un identifiant de compte valide (UUID)."); return;
    }
    setBusy(true);
    try {
      const response = await fetch(`/api/v1/admin/accounts/${id}`, { credentials: "include", cache: "no-store" });
      if (!response.ok) throw new AuthApiError(response.status);
      const account = await response.json() as AccountAccess;
      setTarget(account); setRoles(account.roles);
    } catch (error) { setError(failure(error)); }
    finally { setBusy(false); }
  }

  async function confirm(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!target || !action || busy) return;
    const form = event.currentTarget;
    const password = String(new FormData(form).get("password"));
    form.reset(); // Keep the secret only in this request, never in React state or browser storage.
    setBusy(true); setError(""); setMessage("");
    try {
      const csrfResponse = await fetch("/api/v1/auth/csrf", { credentials: "include", cache: "no-store" });
      if (!csrfResponse.ok) throw new AuthApiError(csrfResponse.status);
      const csrf = await csrfResponse.json() as { headerName: string; token: string };
      const response = await fetch(`/api/v1/admin/accounts/${target.accountId}/${action}`, {
        method: action === "roles" ? "PUT" : "POST", credentials: "include", cache: "no-store",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify(action === "roles" ? { roles, password } : { password }),
      });
      if (!response.ok) throw new AuthApiError(response.status);
      setMessage("Modification enregistrée. Les personnes concernées seront informées.");
      const session = await fetch("/api/v1/auth/me", { credentials: "include", cache: "no-store" });
      setAllowed(session.ok && (await session.json()).roles.includes("DIRECTOR"));
    } catch (error) { setError(failure(error)); }
    finally { setAction(null); setTarget(null); setBusy(false); }
  }

  return <div>
    {(error || message) && <div id="access-feedback" ref={result} tabIndex={-1} role={error ? "alert" : "status"}
      className={`form-feedback ${error ? "error" : "success"}`}>{error || message}</div>}
    {allowed === null ? <p role="status">Vérification de vos droits…</p> : !allowed ? <p>
      Cet espace est réservé aux directeurs. <Link href="/connexion">Revenir à la connexion</Link>
    </p> : <>
      <form className="auth-form" onSubmit={lookup} aria-describedby={error ? "access-feedback" : undefined}>
        <label htmlFor="target-account">Identifiant du compte</label>
        <input ref={search} id="target-account" name="accountId" required maxLength={36} autoComplete="off"
          aria-describedby="target-help" disabled={busy || action !== null} />
        <small id="target-help">Demandez cet identifiant à la personne depuis son écran « Mon compte ». Aucun dossier de licencié n’est recherché.</small>
        <button className="button button-primary" disabled={busy || action !== null}>Afficher le compte</button>
      </form>
      {target && !action && <section aria-label="Accès du compte" className="account-access">
        <h2>Compte sélectionné</h2><p>{target.email}</p><p>{target.accountId}</p>
        <p>{target.enabled ? "Compte activé" : "Compte désactivé"} — {target.eligible ? "Éligible aux rôles administratifs" : "Non éligible : email vérifié et profil actif validé requis"}.</p>
        <fieldset disabled={busy} className="access-roles"><legend>Rôles administratifs souhaités</legend>
          {Object.entries(labels).map(([role, label]) => <label key={role}>
            <input type="checkbox" checked={roles.includes(role)} disabled={!target.eligible && !target.roles.includes(role)}
              onChange={event => setRoles(current => event.target.checked ? [...current, role] : current.filter(value => value !== role))} />{label}
          </label>)}
        </fieldset>
        <button type="button" className="button button-primary" disabled={busy} onClick={() => setAction("roles")}>Vérifier les changements</button>
        <button type="button" className="button button-outline" disabled={busy || !target.enabled} onClick={() => setAction("disable")}>Désactiver ce compte</button>
      </section>}
      {target && action && <section aria-labelledby="confirm-action" className="account-access">
        <h2 ref={confirmation} tabIndex={-1} id="confirm-action">Confirmer l’action</h2>
        <p>Compte : {target.email} ({target.accountId}).</p>
        <p>{action === "disable" ? "Désactiver ce compte : sa session ne permettra plus aucun accès."
          : `Rôles actuels : ${target.roles.map(role => labels[role]).join(", ") || "aucun"}. Nouveaux rôles : ${roles.map(role => labels[role]).join(", ") || "aucun"}.`}</p>
        <p>Le dernier directeur actif ne peut pas être retiré. Ne partagez jamais les comptes.</p>
        <form className="auth-form" onSubmit={confirm}>
          <label htmlFor="director-password">Votre mot de passe</label>
          <input id="director-password" name="password" type="password" autoComplete="current-password" maxLength={128} required disabled={busy} />
          <button className="button button-primary" disabled={busy}>{busy ? "Enregistrement…" : "Confirmer"}</button>
          <button type="button" className="button button-outline" disabled={busy} onClick={() => { restoreSearchFocus.current = true; setAction(null); }}>Annuler</button>
        </form>
      </section>}
    </>}
  </div>;
}
