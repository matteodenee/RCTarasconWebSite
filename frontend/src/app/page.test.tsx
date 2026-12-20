import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import * as publicApi from "@/lib/public-api";
import Home from "./page";

vi.mock("@/lib/public-api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/public-api")>();
  return {
    ...actual,
    getPublicSite: vi.fn(),
    getPublicNewsPage: vi.fn(),
    getPublicPartners: vi.fn(),
    getCurrentSeason: vi.fn(),
  };
});

describe("public home page", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("renders a neutral fallback without unverified claims when no site content is published", async () => {
    vi.mocked(publicApi.getPublicSite).mockResolvedValue(null);
    vi.mocked(publicApi.getPublicNewsPage).mockResolvedValue({
      items: [],
      page: 0,
      size: 3,
      totalElements: 0,
      totalPages: 0,
    });
    vi.mocked(publicApi.getPublicPartners).mockResolvedValue([]);
    vi.mocked(publicApi.getCurrentSeason).mockResolvedValue(null);

    render(await Home());

    expect(
      screen.getByRole("heading", { level: 1, name: "Bienvenue au Rugby Club Tarascon" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { level: 2, name: "Le rugby au cœur de la ville" }),
    ).toBeInTheDocument();
    expect(screen.getByText(/Boulevard Alphonse Daudet/)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /accéder à mon espace/i })).toHaveAttribute(
      "href",
      "/espace-membre",
    );
    expect(screen.queryByText(/2 étoiles/i)).not.toBeInTheDocument();
  });

  it("renders published site settings, latest news, partners, and active season", async () => {
    vi.mocked(publicApi.getPublicSite).mockResolvedValue({
      clubName: "Rugby Club Tarascon",
      publicEmail: "contact@rct.example.org",
      phone: "04 90 00 00 00",
      address: "Stade municipal\n13150 Tarascon",
      introduction: "Le rugby formateur à Tarascon.",
      heroImageRef: "/media/stade.webp",
      heroImageAlt: "Stade du RC Tarascon",
      publishedAt: "2026-12-12T09:00:00Z",
      updatedAt: "2026-12-12T09:00:00Z",
    });
    vi.mocked(publicApi.getPublicNewsPage).mockResolvedValue({
      items: [
        {
          id: "11111111-2222-3333-4444-555555555555",
          title: "Reprise des entraînements",
          summary: "Toutes les catégories reprennent mercredi.",
          imageRef: null,
          imageAlt: null,
          publishedAt: "2026-12-14T18:00:00Z",
        },
      ],
      page: 0,
      size: 3,
      totalElements: 1,
      totalPages: 1,
    });
    vi.mocked(publicApi.getPublicPartners).mockResolvedValue([
      {
        id: "22222222-2222-3333-4444-555555555555",
        name: "Boulangerie Provençale",
        logoRef: "/media/partner.webp",
        logoAlt: "Logo Boulangerie Provençale",
        websiteUrl: "https://boulangerie.example.org",
        kind: "SPONSOR",
        displayOrder: 1,
      },
    ]);
    vi.mocked(publicApi.getCurrentSeason).mockResolvedValue({
      id: "33333333-2222-3333-4444-555555555555",
      name: "2026-2027",
      startDate: "2026-09-01",
      endDate: "2027-06-30",
      status: "ACTIVE",
    });

    render(await Home());

    expect(
      screen.getByRole("heading", { level: 1, name: "Rugby Club Tarascon" }),
    ).toBeInTheDocument();
    expect(screen.getByAltText("Stade du RC Tarascon")).toBeInTheDocument();
    expect(screen.getByText("2026-2027")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Lire l’actualité" })).toHaveAttribute(
      "href",
      "/actualites/11111111-2222-3333-4444-555555555555",
    );
    expect(
      screen.getByRole("link", { name: /Boulangerie Provençale.*nouvel onglet/i }),
    ).toHaveAttribute("rel", "noopener noreferrer");
  });

  it("hides omitted optional fields instead of falling back to defaults when site settings are published", async () => {
    vi.mocked(publicApi.getPublicSite).mockResolvedValue({
      clubName: "RC Tarascon Officiel",
      publicEmail: null,
      phone: null,
      address: null,
      introduction: null,
      heroImageRef: null,
      heroImageAlt: null,
      publishedAt: "2026-12-16T09:00:00Z",
      updatedAt: "2026-12-16T09:00:00Z",
    });
    vi.mocked(publicApi.getPublicNewsPage).mockResolvedValue({
      items: [],
      page: 0,
      size: 3,
      totalElements: 0,
      totalPages: 0,
    });
    vi.mocked(publicApi.getPublicPartners).mockResolvedValue([]);
    vi.mocked(publicApi.getCurrentSeason).mockResolvedValue(null);

    render(await Home());

    expect(
      screen.getByRole("heading", { level: 1, name: "RC Tarascon Officiel" }),
    ).toBeInTheDocument();
    expect(screen.queryByText(/Un club, plusieurs générations/)).not.toBeInTheDocument();
    expect(screen.queryByText(/Boulevard Alphonse Daudet/)).not.toBeInTheDocument();
    expect(screen.queryByText(/06 84 98 47 93/)).not.toBeInTheDocument();
    expect(screen.queryByText(/rugbyclubtarascon@orange\.fr/)).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /^06/ })).not.toBeInTheDocument();
    expect(document.querySelector('a[href^="tel:"]')).toBeNull();
    expect(document.querySelector('a[href^="mailto:"]')).toBeNull();
    expect(
      screen.getByRole("link", { name: /Consulter la fiche officielle FFR/i }),
    ).toHaveAttribute("href", "https://monclubhouse.ffr.fr/clubs/r-c-tarascon");
  });
});
