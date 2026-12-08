-- A season is a time period shared across competitions (e.g. "2023/2024").
-- Which competitions actually ran during it is modelled by competition_season (V8),
-- since not every competition runs every season (AFCON, World Cup qualifiers, etc.).
CREATE TABLE season (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                 VARCHAR(20)  NOT NULL,
    start_date           DATE         NOT NULL,
    end_date             DATE         NOT NULL,

    is_synthetic         BOOLEAN      NOT NULL DEFAULT false,
    data_source_id       BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status  VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by          VARCHAR(255),
    verified_at          TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version              INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT uq_season_name UNIQUE (name),
    CONSTRAINT ck_season_dates CHECK (end_date > start_date),
    CONSTRAINT ck_season_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_season_updated_at
    BEFORE UPDATE ON season
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_season_dates ON season (start_date, end_date);
