import type { Metadata } from "next";
import Link from "next/link";

import {
  formatFrenchDate,
  getPublicNewsPage,
  sanitizeImageAsset,
} from "@/lib/public-api";

export const revalidate = 60;

export const metadata: Metadata = {
  title: "Actualités",
  description: "Les dernières actualités publiées par le Rugby Club Tarascon.",
};

type NewsPageProps = {
  searchParams: Promise<{ page?: string }>;
};

export default async function NewsListPage({ searchParams }: NewsPageProps) {
  const resolvedParams = await searchParams;
  const parsedPage = Number.parseInt(resolvedParams.page ?? "0", 10);
  const currentPage = Number.isNaN(parsedPage) || parsedPage < 0 ? 0 : parsedPage;
  const newsPage = await getPublicNewsPage(currentPage, 10);
  const hasPrevious = newsPage.page > 0;
  const hasNext = newsPage.page + 1 < newsPage.totalPages;

  return (
    <main id="contenu-principal">
      <section className="page-banner">
        <div className="shell">
          <p className="eyebrow">Vie du club</p>
          <h1>Actualités du Rugby Club Tarascon</h1>
          <p>
            Retrouvez les annonces, événements et informations officielles publiées par le
            club.
          </p>
        </div>
      </section>

      <section className="section shell">
        {newsPage.items.length > 0 ? (
          <>
            <div className="card-grid">
              {newsPage.items.map((item) => {
                const image = sanitizeImageAsset(item.imageRef, item.imageAlt);
                const formattedDate = formatFrenchDate(item.publishedAt);

                return (
                  <article className="public-card" key={item.id}>
                    {image ? (
                      <div className="card-media">
                        {/* eslint-disable-next-line @next/next/no-img-element */}
                        <img
                          src={image.src}
                          alt={image.alt}
                          loading="lazy"
                          decoding="async"
                        />
                      </div>
                    ) : null}
                    {formattedDate && item.publishedAt ? (
                      <p className="card-meta">
                        <time dateTime={item.publishedAt}>{formattedDate}</time>
                      </p>
                    ) : null}
                    <h2>{item.title}</h2>
                    {item.summary ? <p>{item.summary}</p> : null}
                    <Link className="card-link" href={`/actualites/${item.id}`}>
                      Lire l’actualité
                    </Link>
                  </article>
                );
              })}
            </div>

            {hasPrevious || hasNext ? (
              <nav className="pagination" aria-label="Pagination des actualités">
                <p className="pagination-status">
                  Page {newsPage.page + 1} sur {Math.max(1, newsPage.totalPages)}
                </p>
                <div className="pagination-actions">
                  {hasPrevious ? (
                    <Link
                      className="button button-outline"
                      href={
                        newsPage.page - 1 === 0
                          ? "/actualites"
                          : `/actualites?page=${newsPage.page - 1}`
                      }
                    >
                      Page précédente
                    </Link>
                  ) : null}
                  {hasNext ? (
                    <Link
                      className="button button-outline"
                      href={`/actualites?page=${newsPage.page + 1}`}
                    >
                      Page suivante
                    </Link>
                  ) : null}
                </div>
              </nav>
            ) : null}
          </>
        ) : (
          <div className="empty-state">
            <h2>Aucune actualité publiée pour le moment</h2>
            <p>
              Revenez prochainement ou{" "}
              <Link className="inline-link" href="/">
                retournez à l’accueil
              </Link>
              .
            </p>
          </div>
        )}
      </section>
    </main>
  );
}
