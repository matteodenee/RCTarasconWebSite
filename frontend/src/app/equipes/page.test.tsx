import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import * as publicApi from "@/lib/public-api";
import TeamsPage from "./page";

vi.mock("@/lib/public-api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/public-api")>();
  return {
    ...actual,
    getCurrentSeason: vi.fn(),
    getSeasonTeams: vi.fn(),
    getPublicTeams: vi.fn(),
  };
});

describe("public teams page", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("renders active season and its teams with birth year ranges", async () => {
    vi.mocked(publicApi.getCurrentSeason).mockResolvedValue({
      id: "11111111-2222-3333-4444-555555555555",
      name: "2026-2027",
      startDate: "2026-09-01",
      endDate: "2027-06-30",
      status: "ACTIVE",
    });
    vi.mocked(publicApi.getSeasonTeams).mockResolvedValue([
      {
        seasonTeamId: "22222222-2222-3333-4444-555555555555",
        seasonId: "11111111-2222-3333-4444-555555555555",
        teamId: "33333333-2222-3333-4444-555555555555",
        name: "U14",
        description: "Minimes",
        birthYearMin: 2013,
        birthYearMax: 2014,
        active: true,
        teamActive: true,
      },
    ]);

    render(await TeamsPage());

    expect(
      screen.getByRole("heading", { level: 1, name: "Équipes et catégories" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Saison 2026-2027" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 3, name: "U14" })).toBeInTheDocument();
    expect(screen.getByText("Années de naissance : 2013 – 2014")).toBeInTheDocument();
  });

  it("falls back to permanent teams when no active season exists", async () => {
    vi.mocked(publicApi.getCurrentSeason).mockResolvedValue(null);
    vi.mocked(publicApi.getPublicTeams).mockResolvedValue([
      {
        id: "44444444-2222-3333-4444-555555555555",
        name: "Seniors",
        description: "Équipe fanion",
        active: true,
      },
    ]);

    render(await TeamsPage());

    expect(screen.getByRole("heading", { level: 2, name: "Équipes du club" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 3, name: "Seniors" })).toBeInTheDocument();
  });

  it("renders an empty state when no team is available", async () => {
    vi.mocked(publicApi.getCurrentSeason).mockResolvedValue(null);
    vi.mocked(publicApi.getPublicTeams).mockResolvedValue([]);

    render(await TeamsPage());

    expect(
      screen.getByRole("heading", { level: 3, name: /Aucune équipe publiée/i }),
    ).toBeInTheDocument();
  });
});
