import Link from "next/link";

const ffrClubUrl = "https://monclubhouse.ffr.fr/clubs/r-c-tarascon";

export default function Home() {
  return (
    <main>
      <section className="hero">
        <div className="shell hero-grid">
          <div>
            <p className="eyebrow">Rugby · Tarascon · Bouches-du-Rhône</p>
            <h1>Bienvenue au Rugby Club Tarascon</h1>
            <p className="hero-copy">Un club, plusieurs générations, la passion du rugby.</p>
            <div className="hero-actions">
              <Link className="button button-primary" href="/espace-membre">
                Accéder à mon espace
              </Link>
              <a className="button button-secondary" href="#contact">Nous contacter</a>
            </div>
          </div>
          <aside className="hero-card" aria-label="Informations essentielles">
            <p className="card-kicker">RC Tarascon</p>
            <p className="card-title">Le rugby au cœur de la ville</p>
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
            </dl>
          </aside>
        </div>
      </section>

      <section className="section shell" id="club">
        <div className="section-heading">
          <p className="eyebrow">Le club</p>
          <h2>Un point d’entrée simple pour la vie du RCT</h2>
          <p>
            Retrouvez les informations utiles du RC Tarascon et, bientôt, vos démarches de
            membre dans un espace unique, accessible sur téléphone comme sur ordinateur.
          </p>
        </div>
        <div className="feature-grid">
          <article>
            <span className="feature-number">01</span>
            <h3>Découvrir</h3>
            <p>Les informations publiques du club, sans publication de données personnelles.</p>
          </article>
          <article>
            <span className="feature-number">02</span>
            <h3>Suivre</h3>
            <p>Un futur espace membre pensé pour des démarches courtes et lisibles.</p>
          </article>
          <article>
            <span className="feature-number">03</span>
            <h3>Participer</h3>
            <p>Un accès direct aux coordonnées publiques pour échanger avec le club.</p>
          </article>
        </div>
      </section>

      <section className="contact-section" id="contact">
        <div className="shell contact-grid">
          <div>
            <p className="eyebrow">Contact</p>
            <h2>Une question sur le club&nbsp;?</h2>
            <p>Contactez directement le Rugby Club Tarascon.</p>
          </div>
          <address className="contact-card">
            <p><strong>Rugby Club Tarascon</strong></p>
            <p>Boulevard Alphonse Daudet<br />13150 Tarascon</p>
            <a href="tel:+33684984793">06 84 98 47 93</a>
            <a href="mailto:rugbyclubtarascon@orange.fr">rugbyclubtarascon@orange.fr</a>
            <a href={ffrClubUrl} rel="noreferrer" target="_blank">
              Consulter la fiche officielle FFR
            </a>
          </address>
        </div>
      </section>
    </main>
  );
}
