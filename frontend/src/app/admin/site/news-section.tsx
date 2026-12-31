"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import {
  AdminWebsiteApiError,
  createAdminNews,
  formatAdminWebsiteError,
  listAdminNews,
  publishAdminNews,
  unpublishAdminNews,
  updateAdminNews,
  validateImageAltPair,
  type AdminNewsItem,
  type NewsPostStatus,
} from "@/lib/admin-website-api";
import { formatFrenchDate, type PageResponse } from "@/lib/public-api";

type NewsSectionProps = {
  onAuthLost: () => void;
};

type NewsFormState = {
  title: string;
  summary: string;
  body: string;
  imageRef: string;
  imageAlt: string;
};

type PendingAction = {
  item: AdminNewsItem;
  kind: "publish" | "unpublish";
};

const EMPTY_FORM: NewsFormState = {
  title: "",
  summary: "",
  body: "",
  imageRef: "",
  imageAlt: "",
};

const STATUS_LABELS: Record<NewsPostStatus, string> = {
  DRAFT: "Brouillon",
  PUBLISHED: "Publiée",
  UNPUBLISHED: "Dépubliée",
};

function toFormState(item: AdminNewsItem): NewsFormState {
  return {
    title: item.title,
    summary: item.summary ?? "",
    body: item.body,
    imageRef: item.imageRef ?? "",
    imageAlt: item.imageAlt ?? "",
  };
}

export function NewsSection({ onAuthLost }: NewsSectionProps) {
  const [statusFilter, setStatusFilter] = useState<NewsPostStatus | "">("");
  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);
  const [data, setData] = useState<PageResponse<AdminNewsItem> | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [editorMode, setEditorMode] = useState<"closed" | "create" | "edit">("closed");
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState<NewsFormState>(EMPTY_FORM);
  const [pendingAction, setPendingAction] = useState<PendingAction | null>(null);
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState<{ error: boolean; text: string } | null>(null);

  const feedbackRef = useRef<HTMLDivElement>(null);
  const formHeadingRef = useRef<HTMLHeadingElement>(null);
  const confirmHeadingRef = useRef<HTMLHeadingElement>(null);
  const onAuthLostRef = useRef(onAuthLost);

  useEffect(() => {
    onAuthLostRef.current = onAuthLost;
  }, [onAuthLost]);

  useEffect(() => {
    const controller = new AbortController();
    void listAdminNews({ page, size: 10, status: statusFilter }, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) {
          setData(result);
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
  }, [page, statusFilter, revision]);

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

  useEffect(() => {
    if (pendingAction) {
      confirmHeadingRef.current?.focus();
    }
  }, [pendingAction]);

  function openCreate() {
    setFeedback(null);
    setPendingAction(null);
    setEditingId(null);
    setForm(EMPTY_FORM);
    setEditorMode("create");
  }

  function openEdit(item: AdminNewsItem) {
    setFeedback(null);
    setPendingAction(null);
    setEditingId(item.id);
    setForm(toFormState(item));
    setEditorMode("edit");
  }

  function closeEditor() {
    setEditorMode("closed");
    setEditingId(null);
    setForm(EMPTY_FORM);
  }

  function reloadList(nextPage = page) {
    setLoadFailed(false);
    setPage(nextPage);
    setRevision((current) => current + 1);
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) {
      return;
    }

    const altError = validateImageAltPair(form.imageRef, form.imageAlt, "l’image de l’actualité");
    if (altError) {
      setFeedback({ error: true, text: altError });
      return;
    }

    setBusy(true);
    setFeedback(null);
    try {
      if (editorMode === "edit" && editingId) {
        await updateAdminNews(editingId, form);
        setFeedback({ error: false, text: "Actualité mise à jour." });
      } else {
        await createAdminNews(form);
        setFeedback({ error: false, text: "Actualité créée en brouillon." });
      }
      closeEditor();
      reloadList(editorMode === "create" ? 0 : page);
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

  async function handleConfirmAction() {
    if (!pendingAction || busy) {
      return;
    }
    const { item, kind } = pendingAction;
    setBusy(true);
    setFeedback(null);
    try {
      if (kind === "publish") {
        await publishAdminNews(item.id);
        setFeedback({ error: false, text: `L’actualité « ${item.title} » est publiée.` });
      } else {
        await unpublishAdminNews(item.id);
        setFeedback({ error: false, text: `L’actualité « ${item.title} » est dépubliée.` });
      }
      setPendingAction(null);
      reloadList();
    } catch (error) {
      if (error instanceof AdminWebsiteApiError && error.status === 401) {
        onAuthLostRef.current();
        return;
      }
      setPendingAction(null);
      setFeedback({ error: true, text: formatAdminWebsiteError(error) });
    } finally {
      setBusy(false);
    }
  }

  const totalPages = data?.totalPages ?? 0;

  return (
    <section aria-labelledby="news-heading" className="admin-section">
      <div className="admin-section-header">
        <h2 id="news-heading">Actualités</h2>
        <button type="button" className="button button-primary" disabled={busy} onClick={openCreate}>
          Nouvelle actualité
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

      <div className="admin-filter-row">
        <label htmlFor="news-status-filter">Filtrer par statut</label>
        <select
          id="news-status-filter"
          disabled={busy || Boolean(pendingAction)}
          value={statusFilter}
          onChange={(event) => {
            setStatusFilter(event.target.value as NewsPostStatus | "");
            setPage(0);
            setLoadFailed(false);
          }}
        >
          <option value="">Toutes</option>
          <option value="DRAFT">Brouillons</option>
          <option value="PUBLISHED">Publiées</option>
          <option value="UNPUBLISHED">Dépubliées</option>
        </select>
      </div>

      {editorMode !== "closed" && (
        <form className="auth-form admin-editor" onSubmit={handleSubmit}>
          <h3 ref={formHeadingRef} tabIndex={-1}>
            {editorMode === "edit" ? "Modifier l’actualité" : "Créer une actualité"}
          </h3>

          <label htmlFor="news-title">
            Titre
            <input
              id="news-title"
              name="title"
              required
              maxLength={200}
              disabled={busy}
              value={form.title}
              onChange={(event) => setForm((current) => ({ ...current, title: event.target.value }))}
            />
          </label>

          <label htmlFor="news-summary">
            Résumé court (optionnel)
            <input
              id="news-summary"
              name="summary"
              maxLength={400}
              disabled={busy}
              value={form.summary}
              onChange={(event) => setForm((current) => ({ ...current, summary: event.target.value }))}
            />
          </label>

          <label htmlFor="news-body">
            Contenu
            <textarea
              id="news-body"
              name="body"
              required
              rows={6}
              disabled={busy}
              value={form.body}
              onChange={(event) => setForm((current) => ({ ...current, body: event.target.value }))}
            />
          </label>

          <div className="field-grid">
            <label htmlFor="news-image-ref">
              Image (optionnelle)
              <input
                id="news-image-ref"
                name="imageRef"
                maxLength={500}
                disabled={busy}
                value={form.imageRef}
                onChange={(event) =>
                  setForm((current) => ({ ...current, imageRef: event.target.value }))
                }
                aria-describedby="news-image-help"
              />
              <small id="news-image-help">Chemin /media/... ou lien https://.</small>
            </label>

            <label htmlFor="news-image-alt">
              Texte alternatif de l’image
              <input
                id="news-image-alt"
                name="imageAlt"
                maxLength={200}
                disabled={busy}
                value={form.imageAlt}
                onChange={(event) =>
                  setForm((current) => ({ ...current, imageAlt: event.target.value }))
                }
              />
              <small>Obligatoire si une image est renseignée.</small>
            </label>
          </div>

          <div className="admin-actions">
            <button type="submit" className="button button-primary" disabled={busy}>
              {busy ? "Enregistrement…" : editorMode === "edit" ? "Enregistrer" : "Créer le brouillon"}
            </button>
            <button
              type="button"
              className="button button-outline admin-outline"
              disabled={busy}
              onClick={closeEditor}
            >
              Annuler
            </button>
          </div>
        </form>
      )}

      {pendingAction && (
        <section aria-labelledby="news-confirm-heading" className="admin-confirm">
          <h3 id="news-confirm-heading" ref={confirmHeadingRef} tabIndex={-1}>
            Confirmer {pendingAction.kind === "publish" ? "la publication" : "la dépublication"}
          </h3>
          <p>
            {pendingAction.kind === "publish"
              ? `Publier l’actualité « ${pendingAction.item.title} » sur le site public ?`
              : `Retirer l’actualité « ${pendingAction.item.title} » du site public ?`}
          </p>
          <div className="admin-actions">
            <button type="button" className="button button-primary" disabled={busy} onClick={handleConfirmAction}>
              Confirmer
            </button>
            <button
              type="button"
              className="button button-outline admin-outline"
              disabled={busy}
              onClick={() => setPendingAction(null)}
            >
              Annuler
            </button>
          </div>
        </section>
      )}

      {data === null ? (
        loadFailed ? (
          <div className="admin-actions">
            <button type="button" className="button button-outline admin-outline" onClick={() => reloadList()}>
              Recharger les actualités
            </button>
          </div>
        ) : (
          <p role="status">Chargement des actualités…</p>
        )
      ) : data.items.length === 0 ? (
        <p className="empty-note">Aucune actualité trouvée pour ce filtre.</p>
      ) : (
        <>
          <ul className="admin-list">
            {data.items.map((item) => {
              const dateLabel = formatFrenchDate(item.publishedAt ?? item.updatedAt);
              return (
                <li key={item.id} className="admin-item">
                  <div className="admin-item-body">
                    <h3>{item.title}</h3>
                    <p className="admin-meta">
                      <span
                        className={`admin-badge${item.status === "PUBLISHED" ? " is-published" : item.status === "UNPUBLISHED" ? " is-muted" : ""}`}
                      >
                        {STATUS_LABELS[item.status]}
                      </span>
                      {dateLabel && <span>{dateLabel}</span>}
                    </p>
                    {item.summary && <p className="admin-summary">{item.summary}</p>}
                  </div>
                  <div className="admin-actions">
                    <button
                      type="button"
                      className="button button-outline admin-outline"
                      disabled={busy || Boolean(pendingAction)}
                      onClick={() => openEdit(item)}
                    >
                      Modifier {item.title}
                    </button>
                    {item.status === "PUBLISHED" ? (
                      <button
                        type="button"
                        className="button button-outline admin-outline"
                        disabled={busy || Boolean(pendingAction)}
                        onClick={() => {
                          setFeedback(null);
                          closeEditor();
                          setPendingAction({ item, kind: "unpublish" });
                        }}
                      >
                        Dépublier {item.title}
                      </button>
                    ) : (
                      <button
                        type="button"
                        className="button button-outline admin-outline"
                        disabled={busy || Boolean(pendingAction)}
                        onClick={() => {
                          setFeedback(null);
                          closeEditor();
                          setPendingAction({ item, kind: "publish" });
                        }}
                      >
                        Publier {item.title}
                      </button>
                    )}
                  </div>
                </li>
              );
            })}
          </ul>

          <div className="pagination">
            <p className="pagination-status">
              Page {page + 1} sur {Math.max(1, totalPages)}
            </p>
            <div className="pagination-actions">
              <button
                type="button"
                className="button button-outline admin-outline"
                disabled={busy || page === 0}
                onClick={() => reloadList(page - 1)}
              >
                Page précédente
              </button>
              <button
                type="button"
                className="button button-outline admin-outline"
                disabled={busy || page + 1 >= totalPages}
                onClick={() => reloadList(page + 1)}
              >
                Page suivante
              </button>
            </div>
          </div>
        </>
      )}
    </section>
  );
}
