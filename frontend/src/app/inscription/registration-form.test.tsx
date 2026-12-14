import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { RegistrationForm } from "./registration-form";

describe("public registration form", () => {
  afterEach(() => vi.restoreAllMocks());

  it("places password confirmation after the password and explains mismatches locally", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch");
    const { container } = render(<RegistrationForm />);
    expect(Array.from(container.querySelectorAll("input")).map(input => input.name)).toEqual([
      "firstName", "lastName", "birthDate", "email", "password", "passwordConfirmation",
    ]);
    fireEvent.change(screen.getByLabelText(/^Mot de passe/), { target: { value: "Strong-passphrase-2026" } });
    fireEvent.change(screen.getByLabelText(/^Confirmer/), { target: { value: "Different-passphrase-2026" } });
    fireEvent.submit(container.querySelector("form")!);
    expect(await screen.findByRole("alert")).toHaveTextContent(/mots de passe ne correspondent pas/i);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("submits the minimal member details with a CSRF token and shows a generic receipt", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(new Response(JSON.stringify({
        token: "csrf-token",
        headerName: "X-XSRF-TOKEN",
        parameterName: "_csrf",
      }), { status: 200, headers: { "Content-Type": "application/json" } }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ status: "ACCEPTED" }), {
        status: 202,
        headers: { "Content-Type": "application/json" },
      }));

    render(<RegistrationForm />);

    fireEvent.change(screen.getByLabelText("Prénom"), { target: { value: "Alice" } });
    fireEvent.change(screen.getByLabelText("Nom"), { target: { value: "Martin" } });
    fireEvent.change(screen.getByLabelText("Date de naissance"), { target: { value: "1987-04-12" } });
    fireEvent.change(screen.getByLabelText("Adresse email"), { target: { value: "parent@example.org" } });
    fireEvent.change(screen.getByLabelText(/^Mot de passe/), { target: { value: "Strong-passphrase-2026" } });
    fireEvent.change(screen.getByLabelText(/^Confirmer le mot de passe/), { target: { value: "Strong-passphrase-2026" } });
    fireEvent.click(screen.getByRole("button", { name: "Créer mon compte" }));

    await screen.findByRole("status");
    expect(screen.getByText(/vous recevrez un lien de vérification/i)).toBeInTheDocument();
    expect(fetchMock).toHaveBeenNthCalledWith(1, "/api/v1/auth/csrf", {
      credentials: "include",
    });
    expect(fetchMock).toHaveBeenNthCalledWith(2, "/api/v1/auth/register", expect.objectContaining({
      method: "POST",
      credentials: "include",
      headers: expect.objectContaining({ "X-XSRF-TOKEN": "csrf-token" }),
      body: JSON.stringify({
        firstName: "Alice",
        lastName: "Martin",
        birthDate: "1987-04-12",
        email: "parent@example.org",
        password: "Strong-passphrase-2026",
      }),
    }));
  });

  it("keeps a safe generic error when the API rejects the request", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(new Response(JSON.stringify({
        token: "csrf-token",
        headerName: "X-XSRF-TOKEN",
        parameterName: "_csrf",
      }), { status: 200, headers: { "Content-Type": "application/json" } }))
      .mockResolvedValueOnce(new Response(null, { status: 400 }));

    render(<RegistrationForm />);
    for (const [label, value] of [
      ["Prénom", "Alice"],
      ["Nom", "Martin"],
      ["Date de naissance", "1987-04-12"],
      ["Adresse email", "parent@example.org"],
      ["Mot de passe", "Strong-passphrase-2026"],
      ["Confirmer le mot de passe", "Strong-passphrase-2026"],
    ]) {
      fireEvent.change(screen.getByLabelText(label === "Mot de passe" ? /^Mot de passe/ : label === "Confirmer le mot de passe" ? /^Confirmer le mot de passe/ : label), {
        target: { value },
      });
    }
    fireEvent.click(screen.getByRole("button", { name: "Créer mon compte" }));

    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent(/vérifiez les informations/i));
  });
});
