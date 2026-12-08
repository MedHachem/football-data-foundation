CREATE TABLE club (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                 VARCHAR(150) NOT NULL,
    short_name           VARCHAR(50),
    country_id           BIGINT       NOT NULL REFERENCES country(id),
    city                 VARCHAR(100),
    founded_year         SMALLINT,
    is_active            BOOLEAN      NOT NULL DEFAULT true,

    -- Provenance
    is_synthetic         BOOLEAN      NOT NULL DEFAULT false,
    data_source_id       BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status  VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by          VARCHAR(255),
    verified_at          TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version              INTEGER      NOT NULL DEFAULT 0,

    -- Search support: diacritic-insensitive, case-insensitive name for autocomplete/similarity.
    normalized_name      TEXT GENERATED ALWAYS AS (lower(f_unaccent_immutable(name))) STORED,

    CONSTRAINT uq_club_name_country UNIQUE (name, country_id),
    CONSTRAINT ck_club_founded_year
        CHECK (founded_year IS NULL OR founded_year BETWEEN 1850 AND 2100),
    CONSTRAINT ck_club_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_club_updated_at
    BEFORE UPDATE ON club
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_club_country ON club (country_id);
CREATE INDEX idx_club_is_synthetic ON club (is_synthetic);
CREATE INDEX idx_club_normalized_name_trgm ON club USING gin (normalized_name gin_trgm_ops);

COMMENT ON TABLE club IS 'Empty in production until real clubs are imported. Dev profile seeds it with is_synthetic=true mock rows; club/competition names may echo real African football entities for realism, but all seeded rows are synthetic test fixtures.';
