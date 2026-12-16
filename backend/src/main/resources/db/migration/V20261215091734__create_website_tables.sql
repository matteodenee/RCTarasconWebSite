CREATE TABLE site_settings (
    id UUID PRIMARY KEY,
    state VARCHAR(20) NOT NULL UNIQUE,
    club_name VARCHAR(150) NOT NULL,
    public_email VARCHAR(255) NULL,
    phone VARCHAR(40) NULL,
    address VARCHAR(300) NULL,
    introduction TEXT NULL,
    hero_image_ref VARCHAR(500) NULL,
    hero_image_alt VARCHAR(200) NULL,
    updated_by UUID NULL,
    published_at TIMESTAMPTZ NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_site_settings_state CHECK (state IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT chk_site_settings_hero_alt
        CHECK (hero_image_ref IS NULL OR (hero_image_alt IS NOT NULL AND length(btrim(hero_image_alt)) > 0))
);

CREATE TABLE news_post (
    id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(400) NULL,
    body TEXT NOT NULL,
    image_ref VARCHAR(500) NULL,
    image_alt VARCHAR(200) NULL,
    status VARCHAR(20) NOT NULL,
    published_at TIMESTAMPTZ NULL,
    created_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_news_post_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'UNPUBLISHED')),
    CONSTRAINT chk_news_post_published_at CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL),
    CONSTRAINT chk_news_post_image_alt
        CHECK (image_ref IS NULL OR (image_alt IS NOT NULL AND length(btrim(image_alt)) > 0))
);

CREATE INDEX idx_news_post_public_feed
    ON news_post (published_at DESC, created_at DESC)
    WHERE status = 'PUBLISHED';

CREATE TABLE partner (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    logo_ref VARCHAR(500) NULL,
    logo_alt VARCHAR(200) NULL,
    website_url VARCHAR(500) NULL,
    kind VARCHAR(30) NOT NULL,
    display_order INTEGER NOT NULL DEFAULT 0,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_partner_kind CHECK (kind IN ('SPONSOR', 'SCHOOL_LABEL')),
    CONSTRAINT chk_partner_display_order CHECK (display_order >= 0),
    CONSTRAINT chk_partner_logo_alt
        CHECK (logo_ref IS NULL OR (logo_alt IS NOT NULL AND length(btrim(logo_alt)) > 0))
);

CREATE INDEX idx_partner_visible_order
    ON partner (kind, display_order ASC, name ASC)
    WHERE visible = TRUE;
