import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { StrictMode } from "react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { ActivationForm } from "./activation-form";

describe("invited account activation", () => {
  afterEach(() => vi.restoreAllMocks());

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
