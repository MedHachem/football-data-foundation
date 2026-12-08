CREATE TABLE player (
    id                          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    first_name                  VARCHAR(100) NOT NULL,
    last_name                   VARCHAR(100) NOT NULL,
    display_name                VARCHAR(200) NOT NULL, -- commonly-known-by name; may differ from "first last"
    date_of_birth               DATE,                   -- nullable: incomplete histories are an explicit edge case
    date_of_birth_confidence    VARCHAR(20)  NOT NULL DEFAULT 'UNKNOWN',
    gender                      VARCHAR(10)  NOT NULL DEFAULT 'MALE',
    nationality_country_id      BIGINT       NOT NULL REFERENCES country(id),
    secondary_nationality_country_id BIGINT  REFERENCES country(id),
    primary_position_id         BIGINT       REFERENCES player_position(id),
    height_cm                   SMALLINT,
    is_retired                  BOOLEAN      NOT NULL DEFAULT false,
    death_date                  DATE,

    -- Provenance. is_synthetic=true marks a row that exists only because the dev
    -- seeder created it (a fictional identity / synthetic career record).
    -- verification_status is a *separate* axis: it simulates where a record sits
    -- in the real data-confirmation pipeline (MOCK/UNVERIFIED/VERIFIED), which the
    -- mock dataset deliberately varies across all three values so the pipeline
    -- itself can be developed and tested. Do not assume is_synthetic=false implies
    -- VERIFIED, or that is_synthetic=true implies MOCK.
    is_synthetic                BOOLEAN      NOT NULL DEFAULT false,
    data_source_id              BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status         VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by                 VARCHAR(255),
    verified_at                 TIMESTAMPTZ,
    created_at                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                     INTEGER      NOT NULL DEFAULT 0,

    normalized_name TEXT GENERATED ALWAYS AS (
        lower(f_unaccent_immutable(first_name || ' ' || last_name))
    ) STORED,

    CONSTRAINT ck_player_dob_confidence
        CHECK (date_of_birth_confidence IN ('EXACT', 'YEAR_ONLY', 'UNKNOWN')),
    CONSTRAINT ck_player_gender CHECK (gender IN ('MALE', 'FEMALE')),
    CONSTRAINT ck_player_height CHECK (height_cm IS NULL OR height_cm BETWEEN 140 AND 220),
    CONSTRAINT ck_player_death_after_birth
        CHECK (death_date IS NULL OR date_of_birth IS NULL OR death_date > date_of_birth),
    CONSTRAINT ck_player_distinct_nationalities
        CHECK (secondary_nationality_country_id IS NULL
               OR secondary_nationality_country_id <> nationality_country_id),
    CONSTRAINT ck_player_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_player_updated_at
    BEFORE UPDATE ON player
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Search / autocomplete support.
CREATE INDEX idx_player_normalized_name_trgm ON player USING gin (normalized_name gin_trgm_ops);
CREATE INDEX idx_player_normalized_name_prefix ON player (normalized_name text_pattern_ops);

-- Common filter/join paths (eligibility and search queries).
CREATE INDEX idx_player_nationality ON player (nationality_country_id);
CREATE INDEX idx_player_position ON player (primary_position_id);
CREATE INDEX idx_player_is_synthetic ON player (is_synthetic);
CREATE INDEX idx_player_verification_status ON player (verification_status);
CREATE INDEX idx_player_dob ON player (date_of_birth);

COMMENT ON TABLE player IS 'Empty in production until real players are imported. Dev profile seeds ~300 fictional players with synthetic career records.';
