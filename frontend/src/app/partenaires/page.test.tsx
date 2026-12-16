import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import * as publicApi from "@/lib/public-api";
import PartnersPage from "./page";

vi.mock("@/lib/public-api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/public-api")>();
  return {
    ...actual,
    getPublicPartners: vi.fn(),
  };
});

describe("public partners page", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("separates sponsors and rugby school labels with safe external links", async () => {
    vi.mocked(publicApi.getPublicPartners).mockResolvedValue([
      {
        id: "11111111-2222-3333-4444-555555555555",
        name: "Garage du Rhône",
        logoRef: "/media/garage.webp",
        logoAlt: "Logo Garage du Rhône",
        websiteUrl: "https://garage.example.org",
        kind: "SPONSOR",
        displayOrder: 1,
      },
      {
        id: "22222222-2222-3333-4444-555555555555",
        name: "Label École de Rugby FFR",
        logoRef: "/media/label-edr.webp",
        logoAlt: "Logo Label École de Rugby",
        websiteUrl: "http://insecure.example.org",
        kind: "SCHOOL_LABEL",
        displayOrder: 2,
      },
    ]);

    render(await PartnersPage());

    expect(
      screen.getByRole("heading", { level: 1, name: "Partenaires et label" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { level: 2, name: "Partenaires et sponsors" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { level: 2, name: "Labellisation École de Rugby" }),
    ).toBeInTheDocument();

    expect(screen.getByAltText("Logo Garage du Rhône")).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "Visiter le site de Garage du Rhône (nouvel onglet)" }),
    ).toHaveAttribute("rel", "noopener noreferrer");

    expect(screen.getByAltText("Logo Label École de Rugby")).toBeInTheDocument();
    expect(
      screen.queryByRole("link", { name: /Label École de Rugby FFR/i }),
    ).not.toBeInTheDocument();
  });

  it("renders empty states when no partners or labels are published", async () => {
    vi.mocked(publicApi.getPublicPartners).mockResolvedValue([]);

    render(await PartnersPage());

    expect(
      screen.getByRole("heading", { level: 3, name: /Aucun partenaire publié/i }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { level: 3, name: /Aucun label publié/i }),
    ).toBeInTheDocument();
  });
});
