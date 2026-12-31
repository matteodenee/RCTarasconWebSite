import { describe, expect, it, vi } from "vitest";

import { metadata as signInMetadata } from "./connexion/page";
import { metadata as memberMetadata } from "./espace-membre/page";
import { metadata as accountsMetadata } from "./admin/comptes/page";
import { metadata as adminSiteMetadata } from "./admin/site/page";
import { metadata } from "./layout";
import robots from "./robots";
import sitemap from "./sitemap";
import { getSiteUrl } from "@/lib/site";

vi.mock("next/navigation", () => ({
  redirect: vi.fn(),
}));

describe("indexing metadata", () => {
  it("publishes stable metadata and public sitemap routes without private paths", () => {
    expect(metadata.title).toEqual({
      default: "RC Tarascon",
      template: "%s | RC Tarascon",
    });
    expect(robots().rules).toEqual(
      expect.objectContaining({
        allow: "/",
        disallow: ["/connexion", "/espace-membre", "/admin", "/api/"],
      }),
    );

    const base = getSiteUrl();
    const entries = sitemap();
    expect(entries).toEqual([
      expect.objectContaining({ url: new URL("/", base).toString(), changeFrequency: "weekly" }),
      expect.objectContaining({ url: new URL("/actualites", base).toString(), changeFrequency: "daily" }),
      expect.objectContaining({ url: new URL("/equipes", base).toString(), changeFrequency: "weekly" }),
      expect.objectContaining({ url: new URL("/partenaires", base).toString(), changeFrequency: "monthly" }),
    ]);

    for (const entry of entries) {
      expect(entry.url).not.toMatch(/\/(connexion|inscription|espace-membre|admin)/);
    }
  });

  it("marks every private entry route as non-indexable", () => {
    expect(signInMetadata.robots).toEqual({ index: false, follow: false });
    expect(memberMetadata.robots).toEqual({ index: false, follow: false });
    expect(accountsMetadata.robots).toEqual({ index: false, follow: false });
    expect(adminSiteMetadata.robots).toEqual({ index: false, follow: false });
  });
});
