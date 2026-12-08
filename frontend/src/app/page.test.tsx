import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import Home from "./page";

describe("public home page", () => {
  it("introduces the club without presenting unverified claims as facts", () => {
    render(<Home />);

    expect(
      screen.getByRole("heading", { level: 1, name: "Bienvenue au Rugby Club Tarascon" }),
    ).toBeInTheDocument();
    expect(screen.getByText(/Boulevard Alphonse Daudet/)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /accéder à mon espace/i })).toHaveAttribute(
      "href",
      "/espace-membre",
    );
    expect(screen.queryByText(/2 étoiles/i)).not.toBeInTheDocument();
  });
});
