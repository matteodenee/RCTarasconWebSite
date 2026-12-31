import { afterEach, describe, expect, it, vi } from "vitest";
import {
  AdminWebsiteApiError,
  formatAdminWebsiteError,
  saveSiteDraft,
  validateImageAltPair,
} from "./admin-website-api";

afterEach(() => vi.unstubAllGlobals());

describe("admin-website-api", () => {
  it("fetches a CSRF token with no-store before PATCH and preserves empty strings", async () => {
    const fetcher = vi.fn(async (url: string, init?: RequestInit) => {
      if (url === "/api/v1/auth/csrf") {
        expect(init?.cache).toBe("no-store");
        expect(init?.credentials).toBe("include");
        return {
          ok: true,
          json: async () => ({ token: "csrf-123", headerName: "X-XSRF-TOKEN" }),
        };
      }
      expect(url).toBe("/api/v1/admin/site/draft");
      expect(init?.method).toBe("PATCH");
      expect(init?.cache).toBe("no-store");
      expect(init?.credentials).toBe("include");
      expect(init?.headers).toMatchObject({
        "Content-Type": "application/json",
        "X-XSRF-TOKEN": "csrf-123",
      });
      expect(JSON.parse(String(init?.body))).toEqual({
        clubName: "RC Tarascon",
        publicEmail: "",
        phone: "",
        address: "",
        introduction: "",
        heroImageRef: "",
        heroImageAlt: "",
      });
      return {
        ok: true,
        json: async () => ({
          hasDraft: true,
          hasPublished: false,
          clubName: "RC Tarascon",
          publicEmail: null,
          phone: null,
          address: null,
          introduction: null,
          heroImageRef: null,
          heroImageAlt: null,
          updatedBy: null,
          publishedAt: null,
          updatedAt: "2026-12-31T10:00:00Z",
        }),
      };
    });
    vi.stubGlobal("fetch", fetcher);

    const saved = await saveSiteDraft({
      clubName: "RC Tarascon",
      publicEmail: "",
      phone: "",
      address: "",
      introduction: "",
      heroImageRef: "",
      heroImageAlt: "",
    });
    expect(saved.hasDraft).toBe(true);
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("validates image alt requirement and translates API errors into clear French", () => {
    expect(validateImageAltPair("/media/club/hero.webp", "", "l’image")).toMatch(/texte alternatif/i);
    expect(validateImageAltPair("/media/club/hero.webp", "Équipe senior", "l’image")).toBeNull();
    expect(validateImageAltPair("", "", "l’image")).toBeNull();

    expect(formatAdminWebsiteError(new AdminWebsiteApiError(400, "heroImageAlt is required"))).toMatch(
      /texte alternatif/i,
    );
    expect(formatAdminWebsiteError(new AdminWebsiteApiError(401))).toMatch(/session a expiré/i);
    expect(formatAdminWebsiteError(new AdminWebsiteApiError(403))).toMatch(/directeurs/i);
    expect(formatAdminWebsiteError(new AdminWebsiteApiError(409))).toMatch(/état actuel/i);
    expect(formatAdminWebsiteError(new Error("network"))).toMatch(/n’a pas abouti/i);
  });
});
