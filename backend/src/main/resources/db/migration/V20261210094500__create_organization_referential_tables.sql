CREATE TABLE season (
    id UUID PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_season_dates CHECK (start_date < end_date),
    CONSTRAINT chk_season_status CHECK (status IN ('PREPARATION', 'INTERSEASON', 'ACTIVE', 'ARCHIVED'))
);

CREATE UNIQUE INDEX uq_season_single_active
    ON season ((true))
    WHERE status = 'ACTIVE';

CREATE TABLE team (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_team_name_lower
    ON team (LOWER(name));

CREATE TABLE season_team (
    id UUID PRIMARY KEY,
    season_id UUID NOT NULL REFERENCES season(id),
    team_id UUID NOT NULL REFERENCES team(id),
    birth_year_min SMALLINT NULL,
    birth_year_max SMALLINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_season_team_season_team UNIQUE (season_id, team_id),
    CONSTRAINT chk_season_team_birth_year_order
        CHECK (birth_year_min IS NULL OR birth_year_max IS NULL OR birth_year_min <= birth_year_max),
    CONSTRAINT chk_season_team_birth_year_min
        CHECK (birth_year_min IS NULL OR birth_year_min BETWEEN 1900 AND 2100),
    CONSTRAINT chk_season_team_birth_year_max
        CHECK (birth_year_max IS NULL OR birth_year_max BETWEEN 1900 AND 2100)
);

CREATE INDEX idx_season_team_season
    ON season_team (season_id);

CREATE INDEX idx_season_team_team
    ON season_team (team_id);

CREATE TABLE club_function (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_club_function_name_lower
    ON club_function (LOWER(name));
