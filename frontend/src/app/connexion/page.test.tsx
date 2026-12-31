import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import SignInPage from "./page";

afterEach(() => vi.unstubAllGlobals());

test("affiche l'identifiant à transmettre et le parcours réservé au directeur", async () => {
  vi.stubGlobal("fetch", vi.fn(async () => ({ ok: true, json: async () => ({ accountId: "a1000000-0000-4000-8000-000000000001", email: "alice@example.org", validationStatus: "VERIFIED", roles: ["USER", "DIRECTOR"] }) })));
  render(<SignInPage />);
  expect(await screen.findByText(/a1000000-0000-4000-8000-000000000001/)).toBeInTheDocument();
  expect(screen.getByRole("link", { name: "Gérer les accès administratifs" })).toHaveAttribute("href", "/admin/comptes");
  expect(screen.getByRole("link", { name: "Administrer le site public" })).toHaveAttribute("href", "/admin/site");
  expect(screen.getByRole("link", { name: "Valider les nouveaux membres" })).toHaveAttribute("href", "/admin/membres");
});

test("connecte un compte en attente sans afficher de données de licenciés, puis déconnecte", async () => {
  let signedIn = false;
  vi.stubGlobal("fetch", vi.fn(async (url: string, options?: RequestInit) => {
    if (url.endsWith("/csrf")) return { ok: true, json: async () => ({ token: "csrf", headerName: "X-XSRF-TOKEN" }) };
    if (url.endsWith("/me")) return { ok: signedIn, status: signedIn ? 200 : 401, json: async () => ({ email: "alice@example.org", validationStatus: "PENDING", roles: [] }) };
    expect(options?.headers).toHaveProperty("X-XSRF-TOKEN", "csrf");
    signedIn = url.endsWith("/login");
    return { ok: true };
  }));
  render(<SignInPage />);
  fireEvent.change(await screen.findByLabelText("Adresse email"), { target: { value: "alice@example.org" } });
  fireEvent.change(screen.getByLabelText("Mot de passe"), { target: { value: "Strong-passphrase-2026" } });
  fireEvent.click(screen.getByRole("button", { name: "Se connecter" }));
  expect(await screen.findByText(/validation par le secrétariat/i)).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /créer.*compte/i })).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: "Se déconnecter" }));
  await waitFor(() => expect(screen.getByRole("button", { name: "Se connecter" })).toBeInTheDocument());
  expect(screen.getByRole("link", { name: /créer.*compte/i })).toHaveAttribute("href", "/inscription");
});

test("annonce une erreur de connexion sans révéler l'existence du compte", async () => {
  vi.stubGlobal("fetch", vi.fn(async (url: string) => url.endsWith("/csrf")
    ? { ok: true, json: async () => ({ token: "csrf", headerName: "X-XSRF-TOKEN" }) }
    : { ok: false, status: 401 }));
  render(<SignInPage />);
  fireEvent.change(await screen.findByLabelText("Adresse email"), { target: { value: "alice@example.org" } });
  fireEvent.change(screen.getByLabelText("Mot de passe"), { target: { value: "wrong" } });
  fireEvent.click(screen.getByRole("button", { name: "Se connecter" }));
  expect(await screen.findByRole("alert")).toHaveTextContent(/connexion impossible/i);
});

test("retrouve une session existante sans ressaisie du mot de passe", async () => {
  vi.stubGlobal("fetch", vi.fn(async () => ({ ok: true, json: async () => ({ email: "alice@example.org", validationStatus: "VERIFIED", roles: ["USER"] }) })));
  render(<SignInPage />);
  expect(await screen.findByRole("button", { name: "Se déconnecter" })).toBeInTheDocument();
  expect(screen.queryByLabelText("Mot de passe")).not.toBeInTheDocument();
});
