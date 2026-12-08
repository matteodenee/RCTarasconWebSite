import { describe, expect, it, vi } from "vitest";

import { metadata as signInMetadata } from "./connexion/page";
import { metadata as memberMetadata } from "./espace-membre/page";
import { metadata } from "./layout";
import robots from "./robots";
import sitemap from "./sitemap";

vi.mock("next/navigation", () => ({
  redirect: vi.fn(),
}));

describe("indexing metadata", () => {
  it("publishes stable metadata for the public site", () => {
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
    expect(sitemap()).toEqual([
      expect.objectContaining({ url: "http://localhost:3000/", changeFrequency: "weekly" }),
    ]);
  });

  it("marks every private entry route as non-indexable", () => {
    expect(signInMetadata.robots).toEqual({ index: false, follow: false });
    expect(memberMetadata.robots).toEqual({ index: false, follow: false });
  });
});
