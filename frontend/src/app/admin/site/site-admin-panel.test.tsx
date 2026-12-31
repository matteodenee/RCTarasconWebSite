import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { SiteAdminPanel } from "./site-admin-panel";

afterEach(() => vi.unstubAllGlobals());

function jsonResponse(body: unknown, status = 200) {
  return {
    ok: status >= 200 && status < 300,
    status,
    headers: { get: () => "application/problem+json" },
    json: async () => body,
  };
}

describe("SiteAdminPanel", () => {
  it.each([["USER"], ["SECRETARY"]])("refuses access for %s without calling admin endpoints", async (role) => {
    const fetcher = vi.fn(async (url: string) => {
      if (url.endsWith("/auth/me")) {
        return jsonResponse({ roles: [role] });
      }
      throw new Error(`Unexpected request: ${url}`);
    });
    vi.stubGlobal("fetch", fetcher);

    render(<SiteAdminPanel />);
    expect(await screen.findByRole("alert")).toHaveTextContent(/réservé aux directeurs/i);
    expect(fetcher.mock.calls.some(([url]) => String(url).includes("/admin/"))).toBe(false);
  });

  it("validates alt text, saves draft, previews, cancels and confirms site publication", async () => {
    let draft = {
      hasDraft: false,
      hasPublished: false,
      clubName: null as string | null,
      publicEmail: null as string | null,
      phone: null as string | null,
      address: null as string | null,
      introduction: null as string | null,
      heroImageRef: null as string | null,
      heroImageAlt: null as string | null,
      updatedBy: null as string | null,
      publishedAt: null as string | null,
      updatedAt: null as string | null,
    };

    const fetcher = vi.fn(async (url: string, init?: RequestInit) => {
      if (url.endsWith("/auth/me")) return jsonResponse({ roles: ["DIRECTOR"] });
      if (url.endsWith("/auth/csrf")) return jsonResponse({ headerName: "X-XSRF-TOKEN", token: "tok" });
      if (url.endsWith("/admin/site/draft") && init?.method === "PATCH") {
        const body = JSON.parse(String(init.body));
        expect(init.headers).toMatchObject({ "X-XSRF-TOKEN": "tok" });
        draft = {
          ...draft,
          hasDraft: true,
          clubName: body.clubName,
          publicEmail: body.publicEmail || null,
          phone: body.phone || null,
          address: body.address || null,
          introduction: body.introduction || null,
          heroImageRef: body.heroImageRef || null,
          heroImageAlt: body.heroImageAlt || null,
          updatedAt: "2026-12-31T10:00:00Z",
        };
        return jsonResponse(draft);
      }
      if (url.endsWith("/admin/site/draft")) return jsonResponse(draft);
      if (url.endsWith("/admin/site/preview")) {
        return jsonResponse({
          clubName: draft.clubName,
          publicEmail: draft.publicEmail,
          phone: draft.phone,
          address: draft.address,
          introduction: draft.introduction,
          heroImageRef: draft.heroImageRef,
          heroImageAlt: draft.heroImageAlt,
          updatedAt: draft.updatedAt,
        });
      }
      if (url.endsWith("/admin/site/publish") && init?.method === "POST") {
        expect(init.headers).toMatchObject({ "X-XSRF-TOKEN": "tok" });
        draft = { ...draft, hasDraft: false, hasPublished: true, publishedAt: "2026-12-31T10:05:00Z" };
        return jsonResponse(draft);
      }
      throw new Error(`Unexpected call: ${init?.method ?? "GET"} ${url}`);
    });
    vi.stubGlobal("fetch", fetcher);

    render(<SiteAdminPanel />);
    const clubNameInput = await screen.findByLabelText("Nom du club");
    fireEvent.change(clubNameInput, { target: { value: "RC Tarascon" } });
    fireEvent.change(screen.getByLabelText(/^Image d’illustration/), {
      target: { value: "/media/club/hero.webp" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Enregistrer le brouillon" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/texte alternatif/i);
    expect(fetcher.mock.calls.some(([, init]) => init?.method === "PATCH")).toBe(false);

    fireEvent.change(screen.getByLabelText(/^Texte alternatif de l’image/), {
      target: { value: "Stade du RC Tarascon" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Enregistrer le brouillon" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/brouillon enregistré/i);

    fireEvent.click(screen.getByRole("button", { name: "Prévisualiser" }));
    expect(await screen.findByRole("heading", { name: "Aperçu avant publication" })).toBeInTheDocument();
    expect(screen.getByAltText("Stade du RC Tarascon")).toHaveAttribute("src", "/media/club/hero.webp");

    fireEvent.click(screen.getByRole("button", { name: "Publier sur le site" }));
    fireEvent.click(screen.getByRole("button", { name: "Annuler" }));
    expect(fetcher.mock.calls.some(([url]) => String(url).endsWith("/publish"))).toBe(false);

    fireEvent.click(screen.getByRole("button", { name: "Publier sur le site" }));
    fireEvent.click(screen.getByRole("button", { name: "Confirmer la publication" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/publiée sur le site public/i);
  });

  it("loads news lazily, creates, edits, confirms publish and handles 409 conflicts", async () => {
    const existing = {
      id: "b1000000-0000-4000-8000-000000000001",
      title: "Match amical",
      summary: "Résumé initial",
      body: "Texte complet",
      imageRef: null,
      imageAlt: null,
      status: "DRAFT" as const,
      publishedAt: null,
      createdBy: null,
      createdAt: "2026-12-30T10:00:00Z",
      updatedAt: "2026-12-30T10:00:00Z",
    };
    let conflictOnPublish = false;

    const fetcher = vi.fn(async (url: string, init?: RequestInit) => {
      if (url.endsWith("/auth/me")) return jsonResponse({ roles: ["DIRECTOR"] });
      if (url.endsWith("/auth/csrf")) return jsonResponse({ headerName: "X-XSRF-TOKEN", token: "tok" });
      if (url.endsWith("/admin/site/draft")) {
        return jsonResponse({
          hasDraft: false, hasPublished: false, clubName: null, publicEmail: null,
          phone: null, address: null, introduction: null, heroImageRef: null,
          heroImageAlt: null, updatedBy: null, publishedAt: null, updatedAt: null,
        });
      }
      if (url.includes("/api/v1/admin/news?") && (!init?.method || init.method === "GET")) {
        return jsonResponse({ items: [existing], page: 0, size: 10, totalElements: 1, totalPages: 1 });
      }
      if (url.endsWith("/api/v1/admin/news") && init?.method === "POST") {
        return jsonResponse({ ...existing, id: "b2000000-0000-4000-8000-000000000002", title: "Tournoi U10" }, 201);
      }
      if (url.endsWith(`/api/v1/admin/news/${existing.id}`) && init?.method === "PATCH") {
        return jsonResponse({ ...existing, title: "Match amical modifié" });
      }
      if (url.endsWith(`/api/v1/admin/news/${existing.id}/publish`) && init?.method === "POST") {
        if (conflictOnPublish) return jsonResponse({ detail: "Already published" }, 409);
        return jsonResponse({ ...existing, status: "PUBLISHED", publishedAt: "2026-12-31T10:00:00Z" });
      }
      throw new Error(`Unexpected call: ${init?.method ?? "GET"} ${url}`);
    });
    vi.stubGlobal("fetch", fetcher);

    render(<SiteAdminPanel />);
    await screen.findByLabelText("Nom du club");
    expect(fetcher.mock.calls.some(([url]) => String(url).includes("/admin/news"))).toBe(false);

    fireEvent.click(screen.getByRole("button", { name: "Actualités" }));
    expect(await screen.findByRole("heading", { name: "Match amical" })).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Nouvelle actualité" }));
    fireEvent.change(screen.getByLabelText("Titre"), { target: { value: "Tournoi U10" } });
    fireEvent.change(screen.getByLabelText("Contenu"), { target: { value: "Rendez-vous samedi." } });
    fireEvent.click(screen.getByRole("button", { name: "Créer le brouillon" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/créée en brouillon/i);

    fireEvent.click(screen.getByRole("button", { name: "Modifier Match amical" }));
    fireEvent.change(screen.getByLabelText("Titre"), { target: { value: "Match amical modifié" } });
    fireEvent.click(screen.getByRole("button", { name: "Enregistrer" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/mise à jour/i);

    fireEvent.click(screen.getByRole("button", { name: "Publier Match amical" }));
    fireEvent.click(screen.getByRole("button", { name: "Confirmer" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/est publiée/i);

    conflictOnPublish = true;
    fireEvent.click(screen.getByRole("button", { name: "Publier Match amical" }));
    fireEvent.click(screen.getByRole("button", { name: "Confirmer" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/état actuel/i);
  });

  it("loads partners lazily, validates logo alt text, creates and toggles visibility", async () => {
    const partner = {
      id: "c1000000-0000-4000-8000-000000000001",
      name: "Boulangerie Locale",
      logoRef: null,
      logoAlt: null,
      websiteUrl: "https://example.org",
      kind: "SPONSOR" as const,
      displayOrder: 1,
      visible: true,
      createdAt: "2026-12-30T10:00:00Z",
      updatedAt: "2026-12-30T10:00:00Z",
    };

    const fetcher = vi.fn(async (url: string, init?: RequestInit) => {
      if (url.endsWith("/auth/me")) return jsonResponse({ roles: ["DIRECTOR"] });
      if (url.endsWith("/auth/csrf")) return jsonResponse({ headerName: "X-XSRF-TOKEN", token: "tok" });
      if (url.endsWith("/admin/site/draft")) {
        return jsonResponse({
          hasDraft: false, hasPublished: false, clubName: null, publicEmail: null,
          phone: null, address: null, introduction: null, heroImageRef: null,
          heroImageAlt: null, updatedBy: null, publishedAt: null, updatedAt: null,
        });
      }
      if (url.includes("/admin/partners?") && (!init?.method || init.method === "GET")) {
        return jsonResponse([partner]);
      }
      if (url.endsWith("/admin/partners") && init?.method === "POST") {
        return jsonResponse({ ...partner, id: "c2000000-0000-4000-8000-000000000002", name: "Label FFR" }, 201);
      }
      if (url.endsWith(`/admin/partners/${partner.id}`) && init?.method === "PATCH") {
        const body = JSON.parse(String(init.body));
        expect(body).toEqual({ visible: false });
        return jsonResponse({ ...partner, visible: false });
      }
      throw new Error(`Unexpected call: ${init?.method ?? "GET"} ${url}`);
    });
    vi.stubGlobal("fetch", fetcher);

    render(<SiteAdminPanel />);
    await screen.findByLabelText("Nom du club");
    expect(fetcher.mock.calls.some(([url]) => String(url).includes("/admin/partners"))).toBe(false);

    fireEvent.click(screen.getByRole("button", { name: "Partenaires et labels" }));
    expect(await screen.findByRole("heading", { name: "Boulangerie Locale" })).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Nouveau partenaire" }));
    fireEvent.change(screen.getByLabelText("Nom"), { target: { value: "Label FFR" } });
    fireEvent.change(screen.getByLabelText(/^Logo \(optionnel\)/), { target: { value: "/media/club/ffr.webp" } });
    fireEvent.click(screen.getByRole("button", { name: "Ajouter" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/texte alternatif/i);

    fireEvent.change(screen.getByLabelText(/^Texte alternatif du logo/), { target: { value: "Logo FFR" } });
    fireEvent.change(screen.getByLabelText("Type"), { target: { value: "SCHOOL_LABEL" } });
    fireEvent.click(screen.getByRole("button", { name: "Ajouter" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/partenaire ajouté/i);

    fireEvent.click(screen.getByRole("button", { name: "Masquer Boulangerie Locale" }));
    await waitFor(() =>
      expect(screen.getByRole("status")).toHaveTextContent(/désormais masqué/i),
    );
  });
});
