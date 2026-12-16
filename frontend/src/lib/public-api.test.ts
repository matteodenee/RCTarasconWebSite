import { afterEach, describe, expect, it, vi } from "vitest";

import {
  getCurrentSeason,
  getPublicNewsDetail,
  getPublicNewsPage,
  getPublicPartners,
  getPublicSite,
  getPublicTeams,
  getSeasonTeams,
  isValidUuid,
  resolveBackendInternalUrl,
  sanitizeExternalUrl,
  sanitizeImageAsset,
} from "./public-api";

afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe("resolveBackendInternalUrl", () => {
  it("uses BACKEND_INTERNAL_URL when valid and trims trailing slash", () => {
    vi.stubEnv("BACKEND_INTERNAL_URL", "http://internal-api:8081/");
    expect(resolveBackendInternalUrl()).toBe("http://internal-api:8081");
  });

  it("ignores invalid BACKEND_INTERNAL_URL and falls back to NODE_ENV default", () => {
    vi.stubEnv("BACKEND_INTERNAL_URL", "ftp://invalid-host");
    vi.stubEnv("NODE_ENV", "production");
    expect(resolveBackendInternalUrl()).toBe("http://backend:8080");

    vi.stubEnv("NODE_ENV", "development");
    expect(resolveBackendInternalUrl()).toBe("http://localhost:8080");
  });
});

describe("URL and media validation helpers", () => {
  it("validates UUIDs strictly", () => {
    expect(isValidUuid("11111111-2222-3333-4444-555555555555")).toBe(true);
    expect(isValidUuid("not-a-uuid")).toBe(false);
    expect(isValidUuid("")).toBe(false);
  });

  it("allows only valid https external URLs", () => {
    expect(sanitizeExternalUrl("https://partenaire.example.org/club")).toBe(
      "https://partenaire.example.org/club",
    );
    expect(sanitizeExternalUrl("http://partenaire.example.org")).toBeNull();
    expect(sanitizeExternalUrl("javascript:alert(1)")).toBeNull();
    expect(sanitizeExternalUrl("not a url")).toBeNull();
  });

  it("allows safe /media/ or https:// images only when alt text is non-empty", () => {
    expect(sanitizeImageAsset("/media/hero.webp", "Terrain du club")).toEqual({
      src: "/media/hero.webp",
      alt: "Terrain du club",
    });
    expect(
      sanitizeImageAsset("https://cdn.example.org/logo.png", "Logo partenaire"),
    ).toEqual({
      src: "https://cdn.example.org/logo.png",
      alt: "Logo partenaire",
    });

    expect(sanitizeImageAsset("/media/hero.webp", "   ")).toBeNull();
    expect(sanitizeImageAsset("/media/../secret.webp", "Alt")).toBeNull();
    expect(sanitizeImageAsset("/media/%2e%2e/secret.webp", "Alt")).toBeNull();
    expect(sanitizeImageAsset("http://cdn.example.org/logo.png", "Alt")).toBeNull();
  });
});

describe("public API fetchers", () => {
  it("returns null or empty collections gracefully on 404 or network failure", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => ({ ok: false, status: 404 })),
    );

    await expect(getPublicSite()).resolves.toBeNull();
    await expect(getCurrentSeason()).resolves.toBeNull();
    await expect(getPublicPartners()).resolves.toEqual([]);
    await expect(getPublicTeams()).resolves.toEqual([]);
    await expect(getPublicNewsPage(-2, 120)).resolves.toEqual({
      items: [],
      page: 0,
      size: 50,
      totalElements: 0,
      totalPages: 0,
    });

    vi.stubGlobal(
      "fetch",
      vi.fn(async () => {
        throw new Error("ECONNREFUSED");
      }),
    );

    await expect(getPublicSite()).resolves.toBeNull();
    await expect(
      getSeasonTeams("11111111-2222-3333-4444-555555555555"),
    ).resolves.toEqual([]);
  });

  it("does not call fetch for invalid news or season UUIDs", async () => {
    const fetchSpy = vi.fn();
    vi.stubGlobal("fetch", fetchSpy);

    await expect(getPublicNewsDetail("invalid-id")).resolves.toBeNull();
    await expect(getSeasonTeams("invalid-id")).resolves.toEqual([]);
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  it("fetches news detail with revalidate 60 for valid UUID", async () => {
    const payload = {
      id: "11111111-2222-3333-4444-555555555555",
      title: "Tournoi de printemps",
      summary: "Résumé",
      body: "Corps complet",
      imageRef: "/media/tournoi.webp",
      imageAlt: "Affiche tournoi",
      publishedAt: "2026-12-10T10:00:00Z",
      updatedAt: "2026-12-10T10:00:00Z",
    };
    const fetchSpy = vi.fn(async () => ({
      ok: true,
      json: async () => payload,
    }));
    vi.stubGlobal("fetch", fetchSpy);

    const detail = await getPublicNewsDetail("11111111-2222-3333-4444-555555555555");
    expect(detail).toEqual(payload);
    expect(fetchSpy).toHaveBeenCalledWith(
      "http://localhost:8080/api/v1/public/news/11111111-2222-3333-4444-555555555555",
      expect.objectContaining({
        next: { revalidate: 60 },
      }),
    );
  });
});
