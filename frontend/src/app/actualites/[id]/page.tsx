import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";

import {
  formatFrenchDate,
  getPublicNewsDetail,
  sanitizeImageAsset,
} from "@/lib/public-api";

type NewsDetailProps = {
  params: Promise<{ id: string }>;
};

export async function generateMetadata({
  params,
}: NewsDetailProps): Promise<Metadata> {
  const { id } = await params;
  const article = await getPublicNewsDetail(id);

  if (!article) {
    return {
      title: "Actualité introuvable",
    };
  }

  return {
    title: article.title,
    description: article.summary ?? "Actualité publiée par le Rugby Club Tarascon.",
  };
}

export default async function NewsDetailPage({ params }: NewsDetailProps) {
  const { id } = await params;
  const article = await getPublicNewsDetail(id);

  if (!article) {
    notFound();
  }

  const image = sanitizeImageAsset(article.imageRef, article.imageAlt);
  const formattedDate = formatFrenchDate(article.publishedAt);
  const paragraphs = article.body
    .split(/\r?\n\s*\r?\n/)
    .map((part) => part.trim())
    .filter(Boolean);

  return (
    <main className="article-shell" id="contenu-principal">
      <Link className="back-link" href="/actualites">
        ← Retour aux actualités
      </Link>

      <article>
        <header className="article-header">
          {formattedDate && article.publishedAt ? (
            <p className="card-meta">
              Publié le <time dateTime={article.publishedAt}>{formattedDate}</time>
            </p>
          ) : null}
          <h1>{article.title}</h1>
          {article.summary ? (
            <p className="article-summary">{article.summary}</p>
          ) : null}
        </header>

        {image ? (
          <div className="article-media">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={image.src} alt={image.alt} decoding="async" />
          </div>
        ) : null}

        <div className="article-body">
          {paragraphs.map((paragraph, index) => (
            <p key={index}>{paragraph}</p>
          ))}
        </div>
      </article>
    </main>
  );
}
