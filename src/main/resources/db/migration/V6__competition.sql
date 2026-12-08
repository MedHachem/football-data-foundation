CREATE TABLE competition (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                 VARCHAR(150) NOT NULL,
    short_name           VARCHAR(50),
    type                 VARCHAR(30)  NOT NULL,
    country_id           BIGINT       REFERENCES country(id), -- null for continental/international competitions
    confederation        VARCHAR(10),
    tier                 SMALLINT,

    -- Provenance
    is_synthetic         BOOLEAN      NOT NULL DEFAULT false,
    data_source_id       BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status  VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by          VARCHAR(255),
    verified_at          TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version              INTEGER      NOT NULL DEFAULT 0,

    normalized_name      TEXT GENERATED ALWAYS AS (lower(f_unaccent_immutable(name))) STORED,

    CONSTRAINT uq_competition_name UNIQUE (name),
    CONSTRAINT ck_competition_type CHECK (type IN (
        'LEAGUE', 'CUP', 'CONTINENTAL_CLUB', 'CONTINENTAL_NATIONAL', 'INTERNATIONAL'
    )),
    CONSTRAINT ck_competition_country_required
        -- Domestic league/cup competitions must be scoped to a country;
        -- continental and international competitions are not.
        CHECK (
            (type IN ('LEAGUE', 'CUP') AND country_id IS NOT NULL)
            OR (type IN ('CONTINENTAL_CLUB', 'CONTINENTAL_NATIONAL', 'INTERNATIONAL'))
        ),
    CONSTRAINT ck_competition_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_competition_updated_at
    BEFORE UPDATE ON competition
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_competition_country ON competition (country_id);
CREATE INDEX idx_competition_type ON competition (type);
CREATE INDEX idx_competition_normalized_name_trgm ON competition USING gin (normalized_name gin_trgm_ops);

COMMENT ON TABLE competition IS 'Empty in production until real competitions are imported. Names may echo real African competitions for dev realism; all dev-seeded rows are is_synthetic=true.';
