import { fireEvent, render, screen } from "@testing-library/react";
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

    render(<ActivationForm token="invitation-token" />);
    fireEvent.change(screen.getByLabelText(/^Nouveau mot de passe/), {
      target: { value: "New-passphrase-2026" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Activer mon compte" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/compte est activé/i);
  });
});
