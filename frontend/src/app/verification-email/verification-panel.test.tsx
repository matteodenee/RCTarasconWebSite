import { render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { VerificationPanel } from "./verification-panel";

describe("email verification panel", () => {
  afterEach(() => vi.restoreAllMocks());

  it("confirms a token once and reports success", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(new Response(JSON.stringify({
        token: "csrf-token",
        headerName: "X-XSRF-TOKEN",
        parameterName: "_csrf",
      }), { status: 200, headers: { "Content-Type": "application/json" } }))
      .mockResolvedValueOnce(new Response(null, { status: 204 }));

    render(<VerificationPanel token="email-token" />);

    expect(await screen.findByText(/votre adresse email est vérifiée/i)).toBeInTheDocument();
  });

  it("does not call the API when the link has no token", () => {
    const fetchMock = vi.spyOn(globalThis, "fetch");

    render(<VerificationPanel token={null} />);

    expect(screen.getByRole("alert")).toHaveTextContent(/lien.*incomplet/i);
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
