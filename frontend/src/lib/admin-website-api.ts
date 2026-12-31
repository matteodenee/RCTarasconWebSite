import type { PageResponse } from "@/lib/public-api";

type CsrfResponse = {
  token: string;
  headerName: string;
};

export type AdminSiteDraft = {
  hasDraft: boolean;
  hasPublished: boolean;
  clubName: string | null;
  publicEmail: string | null;
  phone: string | null;
  address: string | null;
  introduction: string | null;
  heroImageRef: string | null;
  heroImageAlt: string | null;
  updatedBy: string | null;
  publishedAt: string | null;
  updatedAt: string | null;
};

export type SitePreview = {
  clubName: string;
  publicEmail: string | null;
  phone: string | null;
  address: string | null;
  introduction: string | null;
  heroImageRef: string | null;
  heroImageAlt: string | null;
  updatedAt: string | null;
};

export type PatchSiteDraftPayload = {
  clubName: string;
  publicEmail: string;
  phone: string;
  address: string;
  introduction: string;
  heroImageRef: string;
  heroImageAlt: string;
};

export type NewsPostStatus = "DRAFT" | "PUBLISHED" | "UNPUBLISHED";

export type AdminNewsItem = {
  id: string;
  title: string;
  summary: string | null;
  body: string;
  imageRef: string | null;
  imageAlt: string | null;
  status: NewsPostStatus;
  publishedAt: string | null;
  createdBy: string | null;
  createdAt: string;
  updatedAt: string;
};

export type AdminNewsPayload = {
  title: string;
  summary: string;
  body: string;
  imageRef: string;
  imageAlt: string;
};

export type AdminPartnerKind = "SPONSOR" | "SCHOOL_LABEL";

export type AdminPartnerItem = {
  id: string;
  name: string;
  logoRef: string | null;
  logoAlt: string | null;
  websiteUrl: string | null;
  kind: AdminPartnerKind;
  displayOrder: number;
  visible: boolean;
  createdAt: string;
  updatedAt: string;
};

export type AdminPartnerPayload = {
  name: string;
  logoRef: string;
  logoAlt: string;
  websiteUrl: string;
  kind: AdminPartnerKind;
  displayOrder: number;
  visible: boolean;
};

export type AdminPartnerPatchPayload = Partial<AdminPartnerPayload>;

export class AdminWebsiteApiError extends Error {
  constructor(
    readonly status: number,
    readonly detail?: string,
  ) {
    super(detail ? `Admin website API returned ${status}: ${detail}` : `Admin website API returned ${status}`);
  }
}

async function readProblemDetail(response: Response): Promise<string | undefined> {
  try {
    const contentType = response.headers?.get?.("content-type") ?? "";
    if (!contentType.includes("json")) {
      return undefined;
    }
    const body = (await response.json()) as { detail?: unknown; title?: unknown };
    if (typeof body?.detail === "string" && body.detail.trim()) {
      return body.detail.trim();
    }
    if (typeof body?.title === "string" && body.title.trim()) {
      return body.title.trim();
    }
  } catch {
    return undefined;
  }
  return undefined;
}

async function throwForError(response: Response): Promise<never> {
  const detail = await readProblemDetail(response);
  throw new AdminWebsiteApiError(response.status, detail);
}

async function fetchCsrfToken(): Promise<CsrfResponse> {
  const response = await fetch("/api/v1/auth/csrf", {
    credentials: "include",
    cache: "no-store",
  });
  if (!response.ok) {
    await throwForError(response);
  }
  return (await response.json()) as CsrfResponse;
}

async function requestJson<T>(
  path: string,
  options: {
    method: "GET" | "POST" | "PATCH";
    body?: unknown;
    signal?: AbortSignal;
  },
): Promise<T> {
  const headers: Record<string, string> = {
    Accept: "application/json",
  };

  if (options.method !== "GET") {
    const csrf = await fetchCsrfToken();
    headers[csrf.headerName] = csrf.token;
    if (options.body !== undefined) {
      headers["Content-Type"] = "application/json";
    }
  }

  const response = await fetch(path, {
    method: options.method,
    credentials: "include",
    cache: "no-store",
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    signal: options.signal,
  });

  if (!response.ok) {
    await throwForError(response);
  }

  return (await response.json()) as T;
}

export async function checkDirectorAccess(signal?: AbortSignal): Promise<boolean> {
  const response = await fetch("/api/v1/auth/me", {
    credentials: "include",
    cache: "no-store",
    signal,
  });
  if (!response.ok) {
    return false;
  }
  const account = (await response.json()) as { roles?: unknown };
  return Array.isArray(account?.roles) && account.roles.includes("DIRECTOR");
}

export async function getSiteDraft(signal?: AbortSignal): Promise<AdminSiteDraft> {
  return requestJson<AdminSiteDraft>("/api/v1/admin/site/draft", {
    method: "GET",
    signal,
  });
}

export async function saveSiteDraft(payload: PatchSiteDraftPayload): Promise<AdminSiteDraft> {
  return requestJson<AdminSiteDraft>("/api/v1/admin/site/draft", {
    method: "PATCH",
    body: payload,
  });
}

export async function getSitePreview(): Promise<SitePreview> {
  return requestJson<SitePreview>("/api/v1/admin/site/preview", {
    method: "GET",
  });
}

export async function publishSiteDraft(): Promise<void> {
  await requestJson<unknown>("/api/v1/admin/site/publish", {
    method: "POST",
  });
}

export async function listAdminNews(
  options: { page: number; size?: number; status?: NewsPostStatus | "" },
  signal?: AbortSignal,
): Promise<PageResponse<AdminNewsItem>> {
  const params = new URLSearchParams();
  params.set("page", String(Math.max(0, Math.trunc(options.page))));
  params.set("size", String(options.size ?? 10));
  if (options.status) {
    params.set("status", options.status);
  }
  return requestJson<PageResponse<AdminNewsItem>>(`/api/v1/admin/news?${params.toString()}`, {
    method: "GET",
    signal,
  });
}

export async function createAdminNews(payload: AdminNewsPayload): Promise<AdminNewsItem> {
  return requestJson<AdminNewsItem>("/api/v1/admin/news", {
    method: "POST",
    body: payload,
  });
}

export async function updateAdminNews(id: string, payload: AdminNewsPayload): Promise<AdminNewsItem> {
  return requestJson<AdminNewsItem>(`/api/v1/admin/news/${id}`, {
    method: "PATCH",
    body: payload,
  });
}

export async function publishAdminNews(id: string): Promise<AdminNewsItem> {
  return requestJson<AdminNewsItem>(`/api/v1/admin/news/${id}/publish`, {
    method: "POST",
  });
}

export async function unpublishAdminNews(id: string): Promise<AdminNewsItem> {
  return requestJson<AdminNewsItem>(`/api/v1/admin/news/${id}/unpublish`, {
    method: "POST",
  });
}

export async function listAdminPartners(
  includeHidden = true,
  signal?: AbortSignal,
): Promise<AdminPartnerItem[]> {
  return requestJson<AdminPartnerItem[]>(
    `/api/v1/admin/partners?includeHidden=${includeHidden ? "true" : "false"}`,
    {
      method: "GET",
      signal,
    },
  );
}

export async function createAdminPartner(payload: AdminPartnerPayload): Promise<AdminPartnerItem> {
  return requestJson<AdminPartnerItem>("/api/v1/admin/partners", {
    method: "POST",
    body: payload,
  });
}

export async function updateAdminPartner(
  id: string,
  payload: AdminPartnerPatchPayload,
): Promise<AdminPartnerItem> {
  return requestJson<AdminPartnerItem>(`/api/v1/admin/partners/${id}`, {
    method: "PATCH",
    body: payload,
  });
}

export function validateImageAltPair(ref: string, alt: string, label: string): string | null {
  if (ref.trim() && !alt.trim()) {
    return `Renseignez un texte alternatif pour ${label} (accessibilité).`;
  }
  return null;
}

export function formatAdminWebsiteError(error: unknown): string {
  if (error instanceof AdminWebsiteApiError) {
    if (error.status === 400) {
      if (error.detail && /alt/i.test(error.detail)) {
        return "Un texte alternatif est obligatoire lorsqu’une image est renseignée.";
      }
      if (error.detail && /email/i.test(error.detail)) {
        return "L’adresse email saisie n’est pas valide.";
      }
      if (error.detail && /(websiteUrl|https|scheme|URL)/i.test(error.detail)) {
        return "Les liens externes doivent commencer par https:// et les images par /media/ ou https://.";
      }
      return "Vérifiez les champs saisis : certaines valeurs sont invalides ou trop longues.";
    }
    if (error.status === 401) {
      return "Votre session a expiré. Reconnectez-vous.";
    }
    if (error.status === 403) {
      return "Action réservée aux directeurs.";
    }
    if (error.status === 404) {
      return "L’élément demandé est introuvable. Rechargez la page.";
    }
    if (error.status === 409) {
      return "Cette action n’est plus possible dans l’état actuel (brouillon manquant ou statut déjà modifié). Rechargez la page.";
    }
    if (error.status === 429) {
      return "Trop de requêtes. Patientez quelques instants avant de réessayer.";
    }
  }
  return "La requête n’a pas abouti. Vérifiez votre connexion puis rechargez avant de réessayer.";
}
