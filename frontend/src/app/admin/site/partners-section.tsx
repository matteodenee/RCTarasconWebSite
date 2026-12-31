"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import {
  AdminWebsiteApiError,
  createAdminPartner,
  formatAdminWebsiteError,
  listAdminPartners,
  updateAdminPartner,
  validateImageAltPair,
  type AdminPartnerItem,
  type AdminPartnerKind,
} from "@/lib/admin-website-api";

type PartnersSectionProps = {
  onAuthLost: () => void;
};

type PartnerFormState = {
  name: string;
  kind: AdminPartnerKind;
  displayOrder: string;
  visible: boolean;
  websiteUrl: string;
  logoRef: string;
  logoAlt: string;
};

const EMPTY_FORM: PartnerFormState = {
  name: "",
  kind: "SPONSOR",
  displayOrder: "0",
  visible: true,
  websiteUrl: "",
  logoRef: "",
  logoAlt: "",
};

const KIND_LABELS: Record<AdminPartnerKind, string> = {
  SPONSOR: "Partenaire / sponsor",
  SCHOOL_LABEL: "Label École de Rugby",
};

function toFormState(partner: AdminPartnerItem): PartnerFormState {
  return {
    name: partner.name,
    kind: partner.kind,
    displayOrder: String(partner.displayOrder),
    visible: partner.visible,
    websiteUrl: partner.websiteUrl ?? "",
    logoRef: partner.logoRef ?? "",
    logoAlt: partner.logoAlt ?? "",
  };
}

export function PartnersSection({ onAuthLost }: PartnersSectionProps) {
  const [partners, setPartners] = useState<AdminPartnerItem[] | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [revision, setRevision] = useState(0);
  const [editorMode, setEditorMode] = useState<"closed" | "create" | "edit">("closed");
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState<PartnerFormState>(EMPTY_FORM);
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState<{ error: boolean; text: string } | null>(null);

  const feedbackRef = useRef<HTMLDivElement>(null);
  const formHeadingRef = useRef<HTMLHeadingElement>(null);
  const onAuthLostRef = useRef(onAuthLost);

  useEffect(() => {
    onAuthLostRef.current = onAuthLost;
  }, [onAuthLost]);

  useEffect(() => {
    const controller = new AbortController();
    void listAdminPartners(true, controller.signal)
      .then((items) => {
        if (!controller.signal.aborted) {
          setPartners(items);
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
    if (editorMode !== "closed") {
      formHeadingRef.current?.focus();
    }
  }, [editorMode, editingId]);

  function openCreate() {
    setFeedback(null);
    setEditingId(null);
    setForm(EMPTY_FORM);
    setEditorMode("create");
  }

  function openEdit(partner: AdminPartnerItem) {
    setFeedback(null);
    setEditingId(partner.id);
    setForm(toFormState(partner));
    setEditorMode("edit");
  }

  function closeEditor() {
    setEditorMode("closed");
    setEditingId(null);
    setForm(EMPTY_FORM);
  }

  function reloadList() {
    setLoadFailed(false);
    setRevision((current) => current + 1);
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) {
      return;
    }

    const altError = validateImageAltPair(form.logoRef, form.logoAlt, "le logo");
    if (altError) {
      setFeedback({ error: true, text: altError });
      return;
    }

    const parsedOrder = Number.parseInt(form.displayOrder, 10);
    if (Number.isNaN(parsedOrder) || parsedOrder < 0) {
      setFeedback({ error: true, text: "L’ordre d’affichage doit être un nombre entier positif ou nul." });
      return;
    }

    const payload = {
      name: form.name,
      kind: form.kind,
      displayOrder: parsedOrder,
      visible: form.visible,
      websiteUrl: form.websiteUrl,
      logoRef: form.logoRef,
      logoAlt: form.logoAlt,
    };

    setBusy(true);
    setFeedback(null);
    try {
      if (editorMode === "edit" && editingId) {
        await updateAdminPartner(editingId, payload);
        setFeedback({ error: false, text: "Partenaire mis à jour." });
      } else {
        await createAdminPartner(payload);
        setFeedback({ error: false, text: "Partenaire ajouté." });
      }
      closeEditor();
      reloadList();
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

  async function toggleVisibility(partner: AdminPartnerItem) {
    if (busy) {
      return;
    }
    setBusy(true);
    setFeedback(null);
    try {
      await updateAdminPartner(partner.id, { visible: !partner.visible });
      setFeedback({
        error: false,
        text: partner.visible
          ? `« ${partner.name} » est désormais masqué du site public.`
          : `« ${partner.name} » est désormais visible sur le site public.`,
      });
      reloadList();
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

  return (
    <section aria-labelledby="partners-heading" className="admin-section">
      <div className="admin-section-header">
        <h2 id="partners-heading">Partenaires et labels</h2>
        <button type="button" className="button button-primary" disabled={busy} onClick={openCreate}>
          Nouveau partenaire
        </button>
      </div>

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

      {editorMode !== "closed" && (
        <form className="auth-form admin-editor" onSubmit={handleSubmit}>
          <h3 ref={formHeadingRef} tabIndex={-1}>
            {editorMode === "edit" ? "Modifier un partenaire" : "Ajouter un partenaire ou label"}
          </h3>

          <label htmlFor="partner-name">
            Nom
            <input
              id="partner-name"
              name="name"
              required
              maxLength={150}
              disabled={busy}
              value={form.name}
              onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))}
            />
          </label>

          <div className="field-grid">
            <label htmlFor="partner-kind">
              Type
              <select
                id="partner-kind"
                name="kind"
                disabled={busy}
                value={form.kind}
                onChange={(event) =>
                  setForm((current) => ({ ...current, kind: event.target.value as AdminPartnerKind }))
                }
              >
                <option value="SPONSOR">Partenaire / sponsor</option>
                <option value="SCHOOL_LABEL">Label École de Rugby</option>
              </select>
            </label>

            <label htmlFor="partner-order">
              Ordre d’affichage
              <input
                id="partner-order"
                name="displayOrder"
                type="number"
                min={0}
                step={1}
                disabled={busy}
                value={form.displayOrder}
                onChange={(event) =>
                  setForm((current) => ({ ...current, displayOrder: event.target.value }))
                }
              />
            </label>
          </div>

          <label htmlFor="partner-visible" className="admin-checkbox">
            <input
              id="partner-visible"
              name="visible"
              type="checkbox"
              disabled={busy}
              checked={form.visible}
              onChange={(event) =>
                setForm((current) => ({ ...current, visible: event.target.checked }))
              }
            />
            Visible sur le site public
          </label>

          <label htmlFor="partner-url">
            Site web (optionnel)
            <input
              id="partner-url"
              name="websiteUrl"
              type="url"
              maxLength={500}
              disabled={busy}
              value={form.websiteUrl}
              onChange={(event) =>
                setForm((current) => ({ ...current, websiteUrl: event.target.value }))
              }
              aria-describedby="partner-url-help"
            />
            <small id="partner-url-help">Adresse commençant par https:// uniquement.</small>
          </label>

          <div className="field-grid">
            <label htmlFor="partner-logo-ref">
              Logo (optionnel)
              <input
                id="partner-logo-ref"
                name="logoRef"
                maxLength={500}
                disabled={busy}
                value={form.logoRef}
                onChange={(event) =>
                  setForm((current) => ({ ...current, logoRef: event.target.value }))
                }
                aria-describedby="partner-logo-help"
              />
              <small id="partner-logo-help">Chemin /media/... ou lien https://.</small>
            </label>

            <label htmlFor="partner-logo-alt">
              Texte alternatif du logo
              <input
                id="partner-logo-alt"
                name="logoAlt"
                maxLength={200}
                disabled={busy}
                value={form.logoAlt}
                onChange={(event) =>
                  setForm((current) => ({ ...current, logoAlt: event.target.value }))
                }
              />
              <small>Obligatoire si un logo est renseigné.</small>
            </label>
          </div>

          <div className="admin-actions">
            <button type="submit" className="button button-primary" disabled={busy}>
              {busy ? "Enregistrement…" : editorMode === "edit" ? "Enregistrer" : "Ajouter"}
            </button>
            <button type="button" className="button button-outline admin-outline" disabled={busy} onClick={closeEditor}>
              Annuler
            </button>
          </div>
        </form>
      )}

      {partners === null ? (
        loadFailed ? (
          <div className="admin-actions">
            <button type="button" className="button button-outline admin-outline" onClick={reloadList}>
              Recharger les partenaires
            </button>
          </div>
        ) : (
          <p role="status">Chargement des partenaires…</p>
        )
      ) : partners.length === 0 ? (
        <p className="empty-note">Aucun partenaire ou label enregistré pour le moment.</p>
      ) : (
        <ul className="admin-list">
          {partners.map((partner) => (
            <li key={partner.id} className="admin-item">
              <div className="admin-item-body">
                <h3>{partner.name}</h3>
                <p className="admin-meta">
                  <span className="admin-badge">{KIND_LABELS[partner.kind]}</span>
                  <span className={`admin-badge${partner.visible ? " is-published" : " is-muted"}`}>
                    {partner.visible ? "Visible" : "Masqué"}
                  </span>
                  <span>Ordre : {partner.displayOrder}</span>
                </p>
              </div>
              <div className="admin-actions">
                <button
                  type="button"
                  className="button button-outline admin-outline"
                  disabled={busy}
                  onClick={() => openEdit(partner)}
                >
                  Modifier {partner.name}
                </button>
                <button
                  type="button"
                  className="button button-outline admin-outline"
                  disabled={busy}
                  onClick={() => toggleVisibility(partner)}
                >
                  {partner.visible ? `Masquer ${partner.name}` : `Afficher ${partner.name}`}
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
