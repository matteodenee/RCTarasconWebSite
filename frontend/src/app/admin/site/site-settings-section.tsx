"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import {
  AdminWebsiteApiError,
  formatAdminWebsiteError,
  getSiteDraft,
  getSitePreview,
  publishSiteDraft,
  saveSiteDraft,
  validateImageAltPair,
  type AdminSiteDraft,
  type SitePreview,
} from "@/lib/admin-website-api";
import { formatFrenchDate, sanitizeImageAsset } from "@/lib/public-api";

type SiteSettingsSectionProps = {
  onAuthLost: () => void;
};

type SiteFormState = {
  clubName: string;
  introduction: string;
  publicEmail: string;
  phone: string;
  address: string;
  heroImageRef: string;
  heroImageAlt: string;
};

const EMPTY_FORM: SiteFormState = {
  clubName: "",
  introduction: "",
  publicEmail: "",
  phone: "",
  address: "",
  heroImageRef: "",
  heroImageAlt: "",
};

function toFormState(draft: AdminSiteDraft): SiteFormState {
  return {
    clubName: draft.clubName ?? "",
    introduction: draft.introduction ?? "",
    publicEmail: draft.publicEmail ?? "",
    phone: draft.phone ?? "",
    address: draft.address ?? "",
    heroImageRef: draft.heroImageRef ?? "",
    heroImageAlt: draft.heroImageAlt ?? "",
  };
}

function getStatusLabel(draft: AdminSiteDraft): string {
  if (draft.hasDraft && draft.hasPublished) {
    return "Site publié — modifications enregistrées en brouillon";
  }
  if (draft.hasDraft) {
    return "Brouillon enregistré (non encore publié)";
  }
  if (draft.hasPublished) {
    return "Site publié (aucun brouillon en attente)";
  }
  return "Aucun contenu publié pour le moment";
}

export function SiteSettingsSection({ onAuthLost }: SiteSettingsSectionProps) {
  const [draft, setDraft] = useState<AdminSiteDraft | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [revision, setRevision] = useState(0);
  const [form, setForm] = useState<SiteFormState>(EMPTY_FORM);
  const [preview, setPreview] = useState<SitePreview | null>(null);
  const [confirmingPublish, setConfirmingPublish] = useState(false);
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState<{ error: boolean; text: string } | null>(null);

  const feedbackRef = useRef<HTMLDivElement>(null);
  const previewHeadingRef = useRef<HTMLHeadingElement>(null);
  const confirmHeadingRef = useRef<HTMLHeadingElement>(null);
  const onAuthLostRef = useRef(onAuthLost);

  useEffect(() => {
    onAuthLostRef.current = onAuthLost;
  }, [onAuthLost]);

  useEffect(() => {
    const controller = new AbortController();
    void getSiteDraft(controller.signal)
      .then((loaded) => {
        if (!controller.signal.aborted) {
          setDraft(loaded);
          setForm(toFormState(loaded));
          setLoadFailed(false);
        }
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        if (error instanceof AdminWebsiteApiError && error.status === 401) {
          onAuthLostRef.current();
          return;
        }
        setLoadFailed(true);
        setFeedback({ error: true, text: formatAdminWebsiteError(error) });
      });
    return () => controller.abort();
  }, [revision]);

  useEffect(() => {
    if (feedback) {
      feedbackRef.current?.focus();
    }
  }, [feedback]);

  useEffect(() => {
    if (confirmingPublish) {
      confirmHeadingRef.current?.focus();
    }
  }, [confirmingPublish]);

  useEffect(() => {
    if (preview) {
      previewHeadingRef.current?.focus();
    }
  }, [preview]);

  async function handleSaveDraft(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) {
      return;
    }

    const altError = validateImageAltPair(
      form.heroImageRef,
      form.heroImageAlt,
      "l’image d’illustration",
    );
    if (altError) {
      setFeedback({ error: true, text: altError });
      return;
    }

    setBusy(true);
    setFeedback(null);
    setConfirmingPublish(false);
    try {
      const saved = await saveSiteDraft(form);
      setDraft(saved);
      setForm(toFormState(saved));
      setPreview(null);
      setFeedback({ error: false, text: "Brouillon enregistré. Cliquez sur « Publier sur le site » pour le mettre en ligne." });
    } catch (error) {
      if (error instanceof AdminWebsiteApiError && error.status === 401) {
        onAuthLostRef.current();
        return;
      }
      setFeedback({ error: true, text: formatAdminWebsiteError(error) });
    } finally {
      setBusy(false);
    }
  }

  async function handlePreview() {
    if (busy || !draft || (!draft.hasDraft && !draft.hasPublished)) {
      return;
    }
    setBusy(true);
    setFeedback(null);
    try {
      const result = await getSitePreview();
      setPreview(result);
    } catch (error) {
      if (error instanceof AdminWebsiteApiError && error.status === 401) {
        onAuthLostRef.current();
        return;
      }
      setFeedback({ error: true, text: formatAdminWebsiteError(error) });
    } finally {
      setBusy(false);
    }
  }

  async function handleConfirmPublish() {
    if (busy) {
      return;
    }
    setBusy(true);
    setFeedback(null);
    try {
      await publishSiteDraft();
      setConfirmingPublish(false);
      setPreview(null);
      setFeedback({ error: false, text: "La nouvelle présentation est publiée sur le site public." });
      setRevision((current) => current + 1);
    } catch (error) {
      if (error instanceof AdminWebsiteApiError && error.status === 401) {
        onAuthLostRef.current();
        return;
      }
      setConfirmingPublish(false);
      setFeedback({ error: true, text: formatAdminWebsiteError(error) });
    } finally {
      setBusy(false);
    }
  }

  const previewImage = preview
    ? sanitizeImageAsset(preview.heroImageRef, preview.heroImageAlt)
    : null;
  const updatedDate = draft ? formatFrenchDate(draft.updatedAt) : null;
  const publishedDate = draft ? formatFrenchDate(draft.publishedAt) : null;

  return (
    <section aria-labelledby="site-settings-heading" className="admin-section">
      <h2 id="site-settings-heading">Présentation du club</h2>

      {feedback && (
        <div
          ref={feedbackRef}
          tabIndex={-1}
          role={feedback.error ? "alert" : "status"}
          className={`form-feedback ${feedback.error ? "error" : "success"}`}
        >
          {feedback.text}
        </div>
      )}

      {draft === null ? (
        loadFailed ? (
          <div className="admin-actions">
            <button
              type="button"
              className="button button-outline admin-outline"
              onClick={() => {
                setLoadFailed(false);
                setRevision((current) => current + 1);
              }}
            >
              Recharger la présentation
            </button>
          </div>
        ) : (
          <p role="status">Chargement de la configuration du site…</p>
        )
      ) : (
        <>
          <div className="admin-status-box">
            <p>
              <strong>État :</strong> {getStatusLabel(draft)}
            </p>
            {publishedDate && <p>Dernière publication : {publishedDate}</p>}
            {updatedDate && <p>Dernière mise à jour enregistrée : {updatedDate}</p>}
          </div>

          <form className="auth-form" onSubmit={handleSaveDraft}>
            <label htmlFor="site-club-name">
              Nom du club
              <input
                id="site-club-name"
                name="clubName"
                required
                maxLength={150}
                disabled={busy}
                value={form.clubName}
                onChange={(event) => setForm((current) => ({ ...current, clubName: event.target.value }))}
              />
            </label>

            <label htmlFor="site-introduction">
              Texte d’introduction
              <textarea
                id="site-introduction"
                name="introduction"
                rows={4}
                disabled={busy}
                value={form.introduction}
                onChange={(event) =>
                  setForm((current) => ({ ...current, introduction: event.target.value }))
                }
              />
            </label>

            <div className="field-grid">
              <label htmlFor="site-email">
                Email public
                <input
                  id="site-email"
                  name="publicEmail"
                  type="email"
                  maxLength={255}
                  disabled={busy}
                  value={form.publicEmail}
                  onChange={(event) =>
                    setForm((current) => ({ ...current, publicEmail: event.target.value }))
                  }
                />
              </label>

              <label htmlFor="site-phone">
                Téléphone
                <input
                  id="site-phone"
                  name="phone"
                  type="tel"
                  maxLength={40}
                  disabled={busy}
                  value={form.phone}
                  onChange={(event) => setForm((current) => ({ ...current, phone: event.target.value }))}
                />
              </label>
            </div>

            <label htmlFor="site-address">
              Adresse postale
              <input
                id="site-address"
                name="address"
                maxLength={300}
                disabled={busy}
                value={form.address}
                onChange={(event) => setForm((current) => ({ ...current, address: event.target.value }))}
              />
            </label>

            <div className="field-grid">
              <label htmlFor="site-hero-ref">
                Image d’illustration (optionnelle)
                <input
                  id="site-hero-ref"
                  name="heroImageRef"
                  maxLength={500}
                  disabled={busy}
                  value={form.heroImageRef}
                  onChange={(event) =>
                    setForm((current) => ({ ...current, heroImageRef: event.target.value }))
                  }
                  aria-describedby="site-hero-help"
                />
                <small id="site-hero-help">Chemin /media/... ou lien https://.</small>
              </label>

              <label htmlFor="site-hero-alt">
                Texte alternatif de l’image
                <input
                  id="site-hero-alt"
                  name="heroImageAlt"
                  maxLength={200}
                  disabled={busy}
                  value={form.heroImageAlt}
                  onChange={(event) =>
                    setForm((current) => ({ ...current, heroImageAlt: event.target.value }))
                  }
                />
                <small>Obligatoire si une image est renseignée.</small>
              </label>
            </div>

            <div className="admin-actions">
              <button type="submit" className="button button-primary" disabled={busy}>
                {busy ? "Traitement…" : "Enregistrer le brouillon"}
              </button>
              <button
                type="button"
                className="button button-outline admin-outline"
                disabled={busy || (!draft.hasDraft && !draft.hasPublished)}
                onClick={handlePreview}
              >
                Prévisualiser
              </button>
              <button
                type="button"
                className="button button-outline admin-outline"
                disabled={busy || !draft.hasDraft}
                onClick={() => {
                  setFeedback(null);
                  setConfirmingPublish(true);
                }}
              >
                Publier sur le site
              </button>
            </div>
          </form>

          {confirmingPublish && (
            <section aria-labelledby="publish-site-heading" className="admin-confirm">
              <h3 id="publish-site-heading" ref={confirmHeadingRef} tabIndex={-1}>
                Confirmer la publication
              </h3>
              <p>
                Le brouillon actuel remplacera la présentation affichée sur la page d’accueil publique.
              </p>
              <div className="admin-actions">
                <button
                  type="button"
                  className="button button-primary"
                  disabled={busy}
                  onClick={handleConfirmPublish}
                >
                  Confirmer la publication
                </button>
                <button
                  type="button"
                  className="button button-outline admin-outline"
                  disabled={busy}
                  onClick={() => setConfirmingPublish(false)}
                >
                  Annuler
                </button>
              </div>
            </section>
          )}

          {preview && (
            <section aria-labelledby="site-preview-heading" className="admin-preview">
              <h3 id="site-preview-heading" ref={previewHeadingRef} tabIndex={-1}>
                Aperçu avant publication
              </h3>
              <p className="admin-preview-title">{preview.clubName}</p>
              {preview.introduction && <p>{preview.introduction}</p>}
              <dl>
                {preview.publicEmail && (
                  <>
                    <dt>Email public</dt>
                    <dd>{preview.publicEmail}</dd>
                  </>
                )}
                {preview.phone && (
                  <>
                    <dt>Téléphone</dt>
                    <dd>{preview.phone}</dd>
                  </>
                )}
                {preview.address && (
                  <>
                    <dt>Adresse</dt>
                    <dd>{preview.address}</dd>
                  </>
                )}
              </dl>
              {previewImage && (
                /* eslint-disable-next-line @next/next/no-img-element */
                <img src={previewImage.src} alt={previewImage.alt} className="admin-preview-image" />
              )}
              <div className="admin-actions">
                <button
                  type="button"
                  className="button button-outline admin-outline"
                  onClick={() => setPreview(null)}
                >
                  Fermer l’aperçu
                </button>
              </div>
            </section>
          )}
        </>
      )}
    </section>
  );
}
