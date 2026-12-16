const DEFAULT_DEV_BACKEND_URL = "http://localhost:8080";
const DEFAULT_PROD_BACKEND_URL = "http://backend:8080";
const PUBLIC_REVALIDATE_SECONDS = 60;
const FETCH_TIMEOUT_MS = 3000;
const UUID_PATTERN =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export type PartnerKind = "SPONSOR" | "SCHOOL_LABEL";

export type PublicSite = {
  clubName: string;
  publicEmail: string | null;
  phone: string | null;
  address: string | null;
  introduction: string | null;
  heroImageRef: string | null;
  heroImageAlt: string | null;
  publishedAt: string | null;
  updatedAt: string | null;
};

export type PageResponse<T> = {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type PublicNewsSummary = {
  id: string;
  title: string;
  summary: string | null;
  imageRef: string | null;
  imageAlt: string | null;
  publishedAt: string | null;
};

export type PublicNewsDetail = {
  id: string;
  title: string;
  summary: string | null;
  body: string;
  imageRef: string | null;
  imageAlt: string | null;
  publishedAt: string | null;
  updatedAt: string | null;
};

export type PublicPartner = {
  id: string;
  name: string;
  logoRef: string | null;
  logoAlt: string | null;
  websiteUrl: string | null;
  kind: PartnerKind;
  displayOrder: number;
};

export type PublicSeason = {
  id: string;
  name: string;
  startDate: string;
  endDate: string;
  status: string;
};

export type PublicSeasonTeam = {
  seasonTeamId: string;
  seasonId: string;
  teamId: string;
  name: string;
  description: string | null;
  birthYearMin: number | null;
  birthYearMax: number | null;
  active: boolean;
  teamActive: boolean;
};

export type PublicTeam = {
  id: string;
  name: string;
  description: string | null;
  active: boolean;
};

export type SafeImageAsset = {
  src: string;
  alt: string;
};

export function resolveBackendInternalUrl(): string {
  const configured = process.env.BACKEND_INTERNAL_URL?.trim();
  if (configured) {
    try {
      const parsed = new URL(configured);
      if (parsed.protocol === "http:" || parsed.protocol === "https:") {
        return parsed.toString().replace(/\/+$/, "");
      }
    } catch {
      // Fallback to environment default below when BACKEND_INTERNAL_URL is invalid.
    }
  }

  return process.env.NODE_ENV === "production"
    ? DEFAULT_PROD_BACKEND_URL
    : DEFAULT_DEV_BACKEND_URL;
}

export function isValidUuid(value: string | null | undefined): boolean {
  if (!value) {
    return false;
  }
  return UUID_PATTERN.test(value.trim());
}

export function sanitizeExternalUrl(url: string | null | undefined): string | null {
  const trimmed = url?.trim();
  if (!trimmed) {
    return null;
  }

  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol !== "https:" || !parsed.hostname) {
      return null;
    }
    return parsed.toString();
  } catch {
    return null;
  }
}

export function sanitizeImageAsset(
  ref: string | null | undefined,
  alt: string | null | undefined,
): SafeImageAsset | null {
  const trimmedRef = ref?.trim();
  const trimmedAlt = alt?.trim();

  if (!trimmedRef || !trimmedAlt) {
    return null;
  }

  if (trimmedRef.startsWith("/media/")) {
    if (
      trimmedRef.length <= "/media/".length ||
      trimmedRef.includes("..") ||
      trimmedRef.includes("%") ||
      trimmedRef.includes("\\") ||
      /\s/.test(trimmedRef)
    ) {
      return null;
    }
    return { src: trimmedRef, alt: trimmedAlt };
  }

  const httpsUrl = sanitizeExternalUrl(trimmedRef);
  if (!httpsUrl) {
    return null;
  }

  return { src: httpsUrl, alt: trimmedAlt };
}

export function formatFrenchDate(isoString: string | null | undefined): string | null {
  if (!isoString) {
    return null;
  }
  const timestamp = Date.parse(isoString);
  if (Number.isNaN(timestamp)) {
    return null;
  }

  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "long",
    timeZone: "Europe/Paris",
  }).format(new Date(timestamp));
}

async function fetchPublicJson<T>(path: string): Promise<T | null> {
  const baseUrl = resolveBackendInternalUrl();

  try {
    const response = await fetch(`${baseUrl}${path}`, {
      headers: {
        Accept: "application/json",
      },
      next: { revalidate: PUBLIC_REVALIDATE_SECONDS },
      signal: AbortSignal.timeout(FETCH_TIMEOUT_MS),
    });

    if (!response.ok) {
      return null;
    }

    return (await response.json()) as T;
  } catch {
    return null;
  }
}

export async function getPublicSite(): Promise<PublicSite | null> {
  return fetchPublicJson<PublicSite>("/api/v1/public/site");
}

export async function getPublicNewsPage(
  page = 0,
  size = 10,
): Promise<PageResponse<PublicNewsSummary>> {
  const safePage = Number.isFinite(page) ? Math.max(0, Math.trunc(page)) : 0;
  const safeSize = Number.isFinite(size)
    ? Math.min(50, Math.max(1, Math.trunc(size)))
    : 10;

  const data = await fetchPublicJson<PageResponse<PublicNewsSummary>>(
    `/api/v1/public/news?page=${safePage}&size=${safeSize}`,
  );

  if (!data || !Array.isArray(data.items)) {
    return {
      items: [],
      page: safePage,
      size: safeSize,
      totalElements: 0,
      totalPages: 0,
    };
  }

  return data;
}

export async function getPublicNewsDetail(id: string): Promise<PublicNewsDetail | null> {
  if (!isValidUuid(id)) {
    return null;
  }
  return fetchPublicJson<PublicNewsDetail>(`/api/v1/public/news/${id.trim()}`);
}

export async function getPublicPartners(kind?: PartnerKind): Promise<PublicPartner[]> {
  const query =
    kind === "SPONSOR" || kind === "SCHOOL_LABEL" ? `?kind=${kind}` : "";
  const data = await fetchPublicJson<PublicPartner[]>(
    `/api/v1/public/partners${query}`,
  );
  return Array.isArray(data) ? data : [];
}

export async function getCurrentSeason(): Promise<PublicSeason | null> {
  return fetchPublicJson<PublicSeason>("/api/v1/seasons/current");
}

export async function getSeasonTeams(seasonId: string): Promise<PublicSeasonTeam[]> {
  if (!isValidUuid(seasonId)) {
    return [];
  }
  const data = await fetchPublicJson<PublicSeasonTeam[]>(
    `/api/v1/seasons/${seasonId.trim()}/teams`,
  );
  return Array.isArray(data) ? data : [];
}

export async function getPublicTeams(): Promise<PublicTeam[]> {
  const data = await fetchPublicJson<PublicTeam[]>("/api/v1/teams");
  return Array.isArray(data) ? data : [];
}
