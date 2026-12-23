import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import { AccessPanel } from "./access-panel";

const id = "a1000000-0000-4000-8000-000000000001";
afterEach(() => { vi.unstubAllGlobals(); vi.restoreAllMocks(); });
function api(roles = ["USER", "DIRECTOR"], mutationStatus = 204) {
  const fetcher = vi.fn(async (url: string, init?: RequestInit) => {
    if (url.endsWith("/me")) return { ok: true, json: async () => ({ roles }) };
    if (url.endsWith("/csrf")) return { ok: true, json: async () => ({ token: "csrf", headerName: "X-XSRF-TOKEN" }) };
    if (init?.method) return { ok: mutationStatus === 204, status: mutationStatus };
    return { ok: true, json: async () => ({ accountId: id, email: "bob@example.org", enabled: true, eligible: true, roles: [] }) };
  });
  vi.stubGlobal("fetch", fetcher);
  return fetcher;
}
async function selectAccount() {
  fireEvent.change(await screen.findByLabelText("Identifiant du compte"), { target: { value: id } });
  fireEvent.click(screen.getByRole("button", { name: "Afficher le compte" }));
  await screen.findByText("bob@example.org");
}
test("refuse le formulaire sans rôle directeur", async () => {
  api(["USER"]); render(<AccessPanel />);
  expect(await screen.findByText(/réservé aux directeurs/i)).toBeInTheDocument();
  expect(screen.queryByLabelText("Identifiant du compte")).not.toBeInTheDocument();
});
test("confirme explicitement les rôles avec CSRF sans conserver le mot de passe", async () => {
  const fetcher = api();
  const storage = vi.spyOn(Storage.prototype, "setItem");
  render(<AccessPanel />); await selectAccount();
  fireEvent.click(screen.getByLabelText("Directeur"));
  fireEvent.click(screen.getByRole("button", { name: "Vérifier les changements" }));
  expect(fetcher.mock.calls.some(([, init]) => init?.method === "PUT")).toBe(false);
  expect(screen.getByRole("heading", { name: "Confirmer l’action" })).toBeInTheDocument();
  fireEvent.change(screen.getByLabelText("Votre mot de passe"), { target: { value: "Synthetic-password-2026" } });
  fireEvent.click(screen.getByRole("button", { name: "Confirmer" }));
  expect(await screen.findByText(/Modification enregistrée/)).toBeInTheDocument();
  expect(fetcher).toHaveBeenCalledWith(`/api/v1/admin/accounts/${id}/roles`, expect.objectContaining({
    method: "PUT", credentials: "include", headers: expect.objectContaining({ "X-XSRF-TOKEN": "csrf" }),
    body: JSON.stringify({ roles: ["DIRECTOR"], password: "Synthetic-password-2026" }),
  }));
  expect(screen.queryByLabelText("Votre mot de passe")).not.toBeInTheDocument();
  expect(storage).not.toHaveBeenCalled();
});
test("annuler ne provoque aucune mutation", async () => {
  const fetcher = api(); render(<AccessPanel />); await selectAccount();
  fireEvent.click(screen.getByRole("button", { name: "Désactiver ce compte" }));
  fireEvent.click(screen.getByRole("button", { name: "Annuler" }));
  expect(screen.queryByLabelText("Votre mot de passe")).not.toBeInTheDocument();
  await waitFor(() => expect(screen.getByLabelText("Identifiant du compte")).toHaveFocus());
  expect(fetcher.mock.calls.some(([, init]) => init?.method)).toBe(false);
});

test("un identifiant mal formé ne déclenche aucune recherche", async () => {
  const fetcher = api(); render(<AccessPanel />);
  fireEvent.change(await screen.findByLabelText("Identifiant du compte"), { target: { value: "../private" } });
  fireEvent.click(screen.getByRole("button", { name: "Afficher le compte" }));
  expect(await screen.findByRole("alert")).toHaveTextContent(/identifiant de compte valide/);
  expect(fetcher).toHaveBeenCalledTimes(1);
});

test("la désactivation confirmée masque les contrôles si le directeur perd sa session", async () => {
  const fetcher = api(); render(<AccessPanel />); await selectAccount();
  fireEvent.click(screen.getByRole("button", { name: "Désactiver ce compte" }));
  fireEvent.change(screen.getByLabelText("Votre mot de passe"), { target: { value: "Synthetic-password-2026" } });
  fetcher.mockImplementation(async (url: string) => url.endsWith("/csrf")
    ? { ok: true, json: async () => ({ token: "csrf", headerName: "X-XSRF-TOKEN" }) }
    : url.endsWith("/me") ? { ok: false, status: 401 } : { ok: true, status: 204 });
  fireEvent.click(screen.getByRole("button", { name: "Confirmer" }));
  expect(await screen.findByText(/réservé aux directeurs/)).toBeInTheDocument();
  expect(fetcher).toHaveBeenCalledWith(`/api/v1/admin/accounts/${id}/disable`, expect.objectContaining({ method: "POST" }));
});
test.each([403, 409, 500])("annonce un refus %s et efface le secret", async (status) => {
  api(undefined, status); render(<AccessPanel />); await selectAccount();
  fireEvent.click(screen.getByRole("button", { name: "Désactiver ce compte" }));
  fireEvent.change(screen.getByLabelText("Votre mot de passe"), { target: { value: "Synthetic-password-2026" } });
  fireEvent.click(screen.getByRole("button", { name: "Confirmer" }));
  expect(await screen.findByRole("alert")).toBeInTheDocument();
  await waitFor(() => expect(screen.queryByLabelText("Votre mot de passe")).not.toBeInTheDocument());
});
