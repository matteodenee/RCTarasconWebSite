import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import * as publicApi from "@/lib/public-api";
import NewsListPage from "./page";

vi.mock("@/lib/public-api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/public-api")>();
  return {
    ...actual,
    getPublicNewsPage: vi.fn(),
  };
});

describe("public news list page", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("renders paginated articles with French dates and accessible pagination", async () => {
    vi.mocked(publicApi.getPublicNewsPage).mockResolvedValue({
      items: [
        {
          id: "11111111-2222-3333-4444-555555555555",
          title: "Journée portes ouvertes",
          summary: "Venez découvrir l’école de rugby.",
          imageRef: "/media/portes-ouvertes.webp",
          imageAlt: "Jeunes joueurs sur le terrain",
          publishedAt: "2026-12-10T10:00:00Z",
        },
      ],
      page: 1,
      size: 10,
      totalElements: 25,
      totalPages: 3,
    });

    render(await NewsListPage({ searchParams: Promise.resolve({ page: "1" }) }));

    expect(
      screen.getByRole("heading", { level: 1, name: "Actualités du Rugby Club Tarascon" }),
    ).toBeInTheDocument();
    expect(screen.getByText("10 décembre 2026")).toBeInTheDocument();
    expect(screen.getByAltText("Jeunes joueurs sur le terrain")).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Pagination des actualités" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Page précédente" })).toHaveAttribute(
      "href",
      "/actualites",
    );
    expect(screen.getByRole("link", { name: "Page suivante" })).toHaveAttribute(
      "href",
      "/actualites?page=2",
    );
  });

  it("renders an empty state when no news is published", async () => {
    vi.mocked(publicApi.getPublicNewsPage).mockResolvedValue({
      items: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    });

    render(await NewsListPage({ searchParams: Promise.resolve({}) }));

    expect(
      screen.getByRole("heading", { level: 2, name: /Aucune actualité publiée/i }),
    ).toBeInTheDocument();
  });
});
