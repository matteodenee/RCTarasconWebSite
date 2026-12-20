import Link from "next/link";

import {
  formatFrenchDate,
  getCurrentSeason,
  getPublicNewsPage,
  getPublicPartners,
  getPublicSite,
  sanitizeExternalUrl,
  sanitizeImageAsset,
} from "@/lib/public-api";

export const revalidate = 60;

const FFR_CLUB_URL = "https://monclubhouse.ffr.fr/clubs/r-c-tarascon";
const DEFAULT_CLUB_NAME = "Bienvenue au Rugby Club Tarascon";
const DEFAULT_INTRODUCTION = "Un club, plusieurs générations, la passion du rugby.";
const DEFAULT_ADDRESS = "Boulevard Alphonse Daudet\n13150 Tarascon";
const DEFAULT_PHONE = "06 84 98 47 93";
const DEFAULT_EMAIL = "rugbyclubtarascon@orange.fr";

function toPhoneHref(phone: string): string | null {
  const normalized = phone.replace(/[^\d+]/g, "");
  return /\d/.test(normalized) ? `tel:${normalized}` : null;
}

export default async function Home() {
  const [site, newsPage, partners, currentSeason] = await Promise.all([
    getPublicSite(),
    getPublicNewsPage(0, 3),
    getPublicPartners(),
    getCurrentSeason(),
  ]);

  const clubName = site ? site.clubName.trim() || DEFAULT_CLUB_NAME : DEFAULT_CLUB_NAME;
  const introduction = site ? site.introduction?.trim() || null : DEFAULT_INTRODUCTION;
  const rawAddress = site ? site.address?.trim() || null : DEFAULT_ADDRESS;
  const addressLines = rawAddress
    ? rawAddress
        .split(/\r?\n/)
        .map((line) => line.trim())
        .filter(Boolean)
    : [];
  const phone = site ? site.phone?.trim() || null : DEFAULT_PHONE;
  const phoneHref = phone ? toPhoneHref(phone) : null;
  const email = site ? site.publicEmail?.trim() || null : DEFAULT_EMAIL;
  const heroImage = sanitizeImageAsset(site?.heroImageRef, site?.heroImageAlt);
  const latestNews = newsPage.items.slice(0, 3);
  const highlightedPartners = partners.slice(0, 4);

  return (
    <main id="contenu-principal">
      <section className="hero">
        <div className="shell hero-grid">
          <div>
            <p className="eyebrow">Rugby · Tarascon · Bouches-du-Rhône</p>
            <h1>{clubName}</h1>
            {introduction ? <p className="hero-copy">{introduction}</p> : null}
            <div className="hero-actions">
              <Link className="button button-primary" href="/espace-membre">
                Accéder à mon espace
              </Link>
              <Link className="button button-secondary" href="/equipes">
                Voir les équipes
              </Link>
              <a className="button button-secondary" href="#contact">
                Nous contacter
              </a>
            </div>
          </div>

          <div className="hero-aside">
            {heroImage ? (
              <div className="hero-media">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={heroImage.src} alt={heroImage.alt} decoding="async" />
              </div>
            ) : null}
            <aside className="hero-card" aria-label="Informations essentielles">
              <p className="card-kicker">RC Tarascon</p>
              <h2 className="card-title">Le rugby au cœur de la ville</h2>
              <dl>
                <div>
                  <dt>Ville</dt>
                  <dd>Tarascon (13150)</dd>
                </div>
                <div>
                  <dt>Couleurs</dt>
                  <dd>Rouge et jaune</dd>
                </div>
                <div>
                  <dt>Affiliation</dt>
                  <dd>FFR · 5273G</dd>
                </div>
                {currentSeason ? (
                  <div>
                    <dt>Saison en cours</dt>
                    <dd>{currentSeason.name}</dd>
                  </div>
                ) : null}
              </dl>
            </aside>
          </div>
        </div>
      </section>

      <section className="section shell" id="actualites">
        <div className="section-header-row">
          <div className="section-heading">
            <p className="eyebrow">Actualités</p>
            <h2>La vie du club</h2>
            <p>Les dernières informations publiées par le Rugby Club Tarascon.</p>
          </div>
          <Link className="inline-link" href="/actualites">
            Toutes les actualités
          </Link>
        </div>

        {latestNews.length > 0 ? (
          <div className="card-grid">
            {latestNews.map((item) => {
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
                  <h3>{item.title}</h3>
                  {item.summary ? <p>{item.summary}</p> : null}
                  <Link className="card-link" href={`/actualites/${item.id}`}>
                    Lire l’actualité
                  </Link>
                </article>
              );
            })}
          </div>
        ) : (
          <div className="empty-state" style={{ marginTop: "2rem" }}>
            <h3>Aucune actualité publiée pour le moment</h3>
            <p>
              Les prochaines informations du club seront publiées directement dans la
              rubrique <Link className="inline-link" href="/actualites">Actualités</Link>.
            </p>
          </div>
        )}
      </section>

      <section className="section section-alt" id="club">
        <div className="shell">
          <div className="section-heading">
            <p className="eyebrow">Le club</p>
            <h2>Un point d’entrée simple pour la vie du RCT</h2>
            <p>
              Retrouvez les catégories du club, les partenaires et votre espace membre dans
              une interface accessible sur téléphone comme sur ordinateur.
            </p>
          </div>
          <div className="feature-grid">
            <article>
              <span className="feature-number">01</span>
              <h3>Équipes et catégories</h3>
              <p>
                {currentSeason
                  ? `Consultez les catégories ouvertes pour la saison ${currentSeason.name}.`
                  : "Consultez les équipes et catégories actives du Rugby Club Tarascon."}
              </p>
              <p style={{ marginTop: "1rem" }}>
                <Link className="inline-link" href="/equipes">
                  Découvrir les équipes
                </Link>
              </p>
            </article>
            <article>
              <span className="feature-number">02</span>
              <h3>Partenaires et label</h3>
              <p>
                Découvrez les partenaires qui soutiennent le club ainsi que la
                labellisation École de Rugby.
              </p>
              <p style={{ marginTop: "1rem" }}>
                <Link className="inline-link" href="/partenaires">
                  Voir les partenaires
                </Link>
              </p>
            </article>
            <article>
              <span className="feature-number">03</span>
              <h3>Espace membre</h3>
              <p>
                Accédez à votre compte personnel pour préparer vos démarches en toute
                simplicité.
              </p>
              <p style={{ marginTop: "1rem" }}>
                <Link className="inline-link" href="/espace-membre">
                  Accéder à l’espace membre
                </Link>
              </p>
            </article>
          </div>
        </div>
      </section>

      <section className="section shell" id="partenaires">
        <div className="section-header-row">
          <div className="section-heading">
            <p className="eyebrow">Soutien et formation</p>
            <h2>Partenaires et École de Rugby</h2>
            <p>Ils accompagnent les équipes et les jeunes du Rugby Club Tarascon.</p>
          </div>
          <Link className="inline-link" href="/partenaires">
            Tous les partenaires
          </Link>
        </div>

        {highlightedPartners.length > 0 ? (
          <div className="partner-grid">
            {highlightedPartners.map((partner) => {
              const logo = sanitizeImageAsset(partner.logoRef, partner.logoAlt);
              const externalUrl = sanitizeExternalUrl(partner.websiteUrl);

              return (
                <article className="partner-card" key={partner.id}>
                  {logo ? (
                    <div className="partner-logo-wrap">
                      {/* eslint-disable-next-line @next/next/no-img-element */}
                      <img
                        src={logo.src}
                        alt={logo.alt}
                        loading="lazy"
                        decoding="async"
                      />
                    </div>
                  ) : null}
                  <span className="team-badge">
                    {partner.kind === "SCHOOL_LABEL"
                      ? "École de Rugby"
                      : "Partenaire"}
                  </span>
                  <h3>{partner.name}</h3>
                  {externalUrl ? (
                    <a
                      className="card-link"
                      href={externalUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      Visiter le site de {partner.name} (nouvel onglet)
                    </a>
                  ) : null}
                </article>
              );
            })}
          </div>
        ) : (
          <div className="empty-state" style={{ marginTop: "2rem" }}>
            <h3>Partenaires en cours de publication</h3>
            <p>
              Retrouvez prochainement nos partenaires et nos labels sur la page{" "}
              <Link className="inline-link" href="/partenaires">
                Partenaires et label
              </Link>
              .
            </p>
          </div>
        )}
      </section>

      <section className="contact-section" id="contact">
        <div className="shell contact-grid">
          <div>
            <p className="eyebrow">Contact</p>
            <h2>Une question sur le club&nbsp;?</h2>
            <p>Contactez directement le Rugby Club Tarascon.</p>
          </div>
          <address className="contact-card">
            <p>
              <strong>Rugby Club Tarascon</strong>
            </p>
            {addressLines.length > 0 ? (
              <p>
                {addressLines.map((line, index) => (
                  <span key={`${line}-${index}`}>
                    {index > 0 ? <br /> : null}
                    {line}
                  </span>
                ))}
              </p>
            ) : null}
            {phone && phoneHref ? <a href={phoneHref}>{phone}</a> : null}
            {email ? <a href={`mailto:${email}`}>{email}</a> : null}
            <a href={FFR_CLUB_URL} rel="noopener noreferrer" target="_blank">
              Consulter la fiche officielle FFR (nouvel onglet)
            </a>
          </address>
        </div>
      </section>
    </main>
  );
}
