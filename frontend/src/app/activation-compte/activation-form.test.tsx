import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { StrictMode } from "react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { ActivationForm } from "./activation-form";

describe("invited account activation", () => {
  afterEach(() => vi.restoreAllMocks());

  it("reports a password mismatch without rejecting the invitation", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch");
    window.history.replaceState({}, "", "/activation-compte#token=invitation-token");
    const { container } = render(<ActivationForm />);
    await waitFor(() => expect(screen.getByRole("button")).toBeEnabled());
    fireEvent.change(screen.getByLabelText(/^Nouveau/), { target: { value: "Strong-passphrase-2026" } });
    fireEvent.change(screen.getByLabelText(/^Confirmer/), { target: { value: "Different-passphrase-2026" } });
    fireEvent.submit(container.querySelector("form")!);
    expect(await screen.findByRole("alert")).toHaveTextContent(/mots de passe ne correspondent pas/i);
    expect(fetchMock).not.toHaveBeenCalled();
    expect(screen.getByRole("button")).toBeEnabled();
  });

  it("lets the invited person choose a password", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(new Response(JSON.stringify({
        token: "csrf-token",
        headerName: "X-XSRF-TOKEN",
        parameterName: "_csrf",
      }), { status: 200, headers: { "Content-Type": "application/json" } }))
      .mockResolvedValueOnce(new Response(null, { status: 204 }));

    window.history.replaceState({}, "", "/activation-compte#token=invitation-token");
    render(<StrictMode><ActivationForm /></StrictMode>);
    fireEvent.change(screen.getByLabelText(/^Nouveau mot de passe/), {
      target: { value: "New-passphrase-2026" },
    });
    fireEvent.change(screen.getByLabelText(/^Confirmer le mot de passe/), {
      target: { value: "New-passphrase-2026" },
    });
    const submit = screen.getByRole("button", { name: "Activer mon compte" });
    await waitFor(() => expect(submit).toBeEnabled());
    fireEvent.click(submit);

    expect(await screen.findByRole("status")).toHaveTextContent(/compte est activé/i);
  });
});
