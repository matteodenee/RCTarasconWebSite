import type { Metadata } from "next";
import Link from "next/link";

import {
  getPublicPartners,
  sanitizeExternalUrl,
  sanitizeImageAsset,
  type PublicPartner,
} from "@/lib/public-api";

export const revalidate = 60;

export const metadata: Metadata = {
  title: "Partenaires et label",
  description:
    "Les partenaires, sponsors et la labellisation École de Rugby du Rugby Club Tarascon.",
};

function PartnerCard({ partner }: { partner: PublicPartner }) {
  const logo = sanitizeImageAsset(partner.logoRef, partner.logoAlt);
  const externalUrl = sanitizeExternalUrl(partner.websiteUrl);

  return (
    <article className="partner-card">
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
}

export default async function PartnersPage() {
  const partners = await getPublicPartners();
  const sponsors = partners.filter((partner) => partner.kind === "SPONSOR");
  const schoolLabels = partners.filter(
    (partner) => partner.kind === "SCHOOL_LABEL",
  );

  return (
    <main id="contenu-principal">
      <section className="page-banner">
        <div className="shell">
          <p className="eyebrow">Soutien et reconnaissance</p>
          <h1>Partenaires et label</h1>
          <p>
            Le Rugby Club Tarascon remercie ses partenaires ainsi que les acteurs qui
            accompagnent l’École de Rugby.
          </p>
        </div>
      </section>

      <section className="section shell">
        <div className="section-heading">
          <p className="eyebrow">Partenaires</p>
          <h2>Partenaires et sponsors</h2>
          <p>Les entreprises et institutions qui soutiennent la vie du club.</p>
        </div>

        {sponsors.length > 0 ? (
          <div className="partner-grid">
            {sponsors.map((partner) => (
              <PartnerCard key={partner.id} partner={partner} />
            ))}
          </div>
        ) : (
          <div className="empty-state" style={{ marginTop: "2rem" }}>
            <h3>Aucun partenaire publié pour le moment</h3>
            <p>Les partenaires du club seront bientôt présentés sur cette page.</p>
          </div>
        )}
      </section>

      <section className="section section-alt">
        <div className="shell">
          <div className="section-heading">
            <p className="eyebrow">Formation des jeunes</p>
            <h2>Labellisation École de Rugby</h2>
            <p>
              Les distinctions officielles publiées par le club pour son École de Rugby.
            </p>
          </div>

          {schoolLabels.length > 0 ? (
            <div className="partner-grid">
              {schoolLabels.map((partner) => (
                <PartnerCard key={partner.id} partner={partner} />
              ))}
            </div>
          ) : (
            <div className="empty-state" style={{ marginTop: "2rem" }}>
              <h3>Aucun label publié pour le moment</h3>
              <p>
                Les distinctions officielles seront publiées ici dès leur validation.{" "}
                <Link className="inline-link" href="/">
                  Retour à l’accueil
                </Link>
              </p>
            </div>
          )}
        </div>
      </section>
    </main>
  );
}
