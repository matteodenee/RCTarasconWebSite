import type { Metadata } from "next";
import Link from "next/link";

import {
  formatFrenchDate,
  getCurrentSeason,
  getPublicTeams,
  getSeasonTeams,
} from "@/lib/public-api";

export const revalidate = 60;

export const metadata: Metadata = {
  title: "Équipes",
  description: "Les équipes et catégories du Rugby Club Tarascon.",
};

function formatBirthYearRange(
  minYear: number | null,
  maxYear: number | null,
): string | null {
  if (minYear !== null && maxYear !== null) {
    if (minYear === maxYear) {
      return `Année de naissance : ${minYear}`;
    }
    return `Années de naissance : ${minYear} – ${maxYear}`;
  }
  if (minYear !== null) {
    return `À partir de l’année de naissance ${minYear}`;
  }
  if (maxYear !== null) {
    return `Jusqu’à l’année de naissance ${maxYear}`;
  }
  return null;
}

export default async function TeamsPage() {
  const currentSeason = await getCurrentSeason();
  const seasonTeams = currentSeason
    ? (await getSeasonTeams(currentSeason.id)).filter(
        (team) => team.active && team.teamActive,
      )
    : [];
  const fallbackTeams = currentSeason
    ? []
    : (await getPublicTeams()).filter((team) => team.active);

  const startLabel = currentSeason
    ? formatFrenchDate(currentSeason.startDate)
    : null;
  const endLabel = currentSeason
    ? formatFrenchDate(currentSeason.endDate)
    : null;

  return (
    <main id="contenu-principal">
      <section className="page-banner">
        <div className="shell">
          <p className="eyebrow">Organisation sportive</p>
          <h1>Équipes et catégories</h1>
          <p>
            Découvrez les catégories du Rugby Club Tarascon et les tranches d’âges
            associées pour la saison.
          </p>
        </div>
      </section>

      <section className="section shell">
        {currentSeason ? (
          <div className="season-banner">
            <div>
              <h2>Saison {currentSeason.name}</h2>
              {startLabel && endLabel ? (
                <p>
                  Du {startLabel} au {endLabel}
                </p>
              ) : null}
            </div>
            <Link className="button button-outline" href="/espace-membre">
              Accéder à l’espace membre
            </Link>
          </div>
        ) : (
          <div className="section-heading">
            <p className="eyebrow">Catégories permanentes</p>
            <h2>Équipes du club</h2>
            <p>
              Aucune saison active n’est publiée pour le moment ; voici les équipes
              actives du club.
            </p>
          </div>
        )}

        {currentSeason && seasonTeams.length > 0 ? (
          <div className="card-grid">
            {seasonTeams.map((team) => {
              const birthRange = formatBirthYearRange(
                team.birthYearMin,
                team.birthYearMax,
              );

              return (
                <article className="public-card" key={team.seasonTeamId}>
                  {birthRange ? (
                    <span className="team-badge">{birthRange}</span>
                  ) : null}
                  <h3>{team.name}</h3>
                  {team.description ? <p>{team.description}</p> : null}
                </article>
              );
            })}
          </div>
        ) : !currentSeason && fallbackTeams.length > 0 ? (
          <div className="card-grid">
            {fallbackTeams.map((team) => (
              <article className="public-card" key={team.id}>
                <h3>{team.name}</h3>
                {team.description ? <p>{team.description}</p> : null}
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state" style={{ marginTop: "2rem" }}>
            <h3>Aucune équipe publiée pour le moment</h3>
            <p>
              Les catégories de la saison seront affichées ici dès leur mise en ligne.{" "}
              <Link className="inline-link" href="/">
                Retour à l’accueil
              </Link>
            </p>
          </div>
        )}
      </section>
    </main>
  );
}
