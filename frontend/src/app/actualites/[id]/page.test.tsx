import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import * as publicApi from "@/lib/public-api";
import NewsDetailPage, { generateMetadata } from "./page";

const { mockNotFound } = vi.hoisted(() => ({
  mockNotFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

vi.mock("next/navigation", () => ({
  notFound: mockNotFound,
}));

vi.mock("@/lib/public-api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/public-api")>();
  return {
    ...actual,
    getPublicNewsDetail: vi.fn(),
  };
});

describe("public news detail page", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("renders article paragraphs safely and generates dynamic metadata", async () => {
    const id = "11111111-2222-3333-4444-555555555555";
    vi.mocked(publicApi.getPublicNewsDetail).mockResolvedValue({
      id,
      title: "Victoire des seniors",
      summary: "Beau match à domicile.",
      body: "Premier paragraphe avec <strong>balise</strong>.\n\nDeuxième paragraphe.",
      imageRef: "/media/match.webp",
      imageAlt: "Action de match",
      publishedAt: "2026-12-14T15:00:00Z",
      updatedAt: "2026-12-14T15:00:00Z",
    });

    const meta = await generateMetadata({ params: Promise.resolve({ id }) });
    expect(meta).toEqual({
      title: "Victoire des seniors",
      description: "Beau match à domicile.",
    });

    render(await NewsDetailPage({ params: Promise.resolve({ id }) }));

    expect(
      screen.getByRole("heading", { level: 1, name: "Victoire des seniors" }),
    ).toBeInTheDocument();
    expect(screen.getByText(/Premier paragraphe avec <strong>balise<\/strong>\./)).toBeInTheDocument();
    expect(screen.getByText("Deuxième paragraphe.")).toBeInTheDocument();
    expect(screen.getByAltText("Action de match")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Retour aux actualités/i })).toHaveAttribute(
      "href",
      "/actualites",
    );
  });

  it("calls notFound when the article is missing or unpublished", async () => {
    vi.mocked(publicApi.getPublicNewsDetail).mockResolvedValue(null);

    await expect(
      NewsDetailPage({ params: Promise.resolve({ id: "invalid" }) }),
    ).rejects.toThrow("NEXT_NOT_FOUND");
    expect(mockNotFound).toHaveBeenCalledTimes(1);

    const meta = await generateMetadata({ params: Promise.resolve({ id: "invalid" }) });
    expect(meta).toEqual({ title: "Actualité introuvable" });
  });
});
