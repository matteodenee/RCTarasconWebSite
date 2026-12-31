"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { checkDirectorAccess } from "@/lib/admin-website-api";
import { NewsSection } from "./news-section";
import { PartnersSection } from "./partners-section";
import { SiteSettingsSection } from "./site-settings-section";

type TabKey = "site" | "news" | "partners";

const TABS: { key: TabKey; label: string }[] = [
  { key: "site", label: "Présentation du club" },
  { key: "news", label: "Actualités" },
  { key: "partners", label: "Partenaires et labels" },
];

export function SiteAdminPanel() {
  const [allowed, setAllowed] = useState<boolean | null>(null);
  const [sessionExpired, setSessionExpired] = useState(false);
  const [activeTab, setActiveTab] = useState<TabKey>("site");

  useEffect(() => {
    const controller = new AbortController();
    void checkDirectorAccess(controller.signal)
      .then((isDirector) => {
        if (!controller.signal.aborted) {
          setAllowed(isDirector);
        }
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setAllowed(false);
        }
      });
    return () => controller.abort();
  }, []);

  function handleAuthLost() {
    setSessionExpired(true);
    setAllowed(false);
  }

  if (allowed === null) {
    return <p role="status">Vérification de vos droits…</p>;
  }

  if (!allowed) {
    return (
      <div role="alert" className="form-feedback error">
        <p>
          {sessionExpired
            ? "Votre session a expiré. Reconnectez-vous pour poursuivre."
            : "Cet espace est réservé aux directeurs."}{" "}
          <Link href="/connexion">Revenir à la connexion</Link>
        </p>
      </div>
    );
  }

  return (
    <div className="admin-panel">
      <nav aria-label="Rubriques d’administration du site" className="admin-tabs">
        {TABS.map((tab) => (
          <button
            key={tab.key}
            type="button"
            className={`admin-tab${activeTab === tab.key ? " is-active" : ""}`}
            aria-pressed={activeTab === tab.key}
            onClick={() => setActiveTab(tab.key)}
          >
            {tab.label}
          </button>
        ))}
      </nav>

      {activeTab === "site" && <SiteSettingsSection onAuthLost={handleAuthLost} />}
      {activeTab === "news" && <NewsSection onAuthLost={handleAuthLost} />}
      {activeTab === "partners" && <PartnersSection onAuthLost={handleAuthLost} />}
    </div>
  );
}
