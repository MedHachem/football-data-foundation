-- One edition of a competition (e.g. "CAF Champions League, 2023/2024").
-- This is the join point that player_competition_participation and player_trophy
-- reference, rather than referencing competition and season independently -
-- that would allow "Player X participated in Y" without pinning down which edition.
CREATE TABLE competition_season (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    competition_id       BIGINT       NOT NULL REFERENCES competition(id),
    season_id            BIGINT       NOT NULL REFERENCES season(id),
    start_date           DATE, -- overrides season.start_date if this edition ran on a different schedule
    end_date             DATE,
    is_active            BOOLEAN      NOT NULL DEFAULT true, -- false = edition cancelled/did not take place

    is_synthetic         BOOLEAN      NOT NULL DEFAULT false,
    data_source_id       BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status  VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by          VARCHAR(255),
    verified_at          TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version              INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT uq_competition_season UNIQUE (competition_id, season_id),
    CONSTRAINT ck_competition_season_dates
        CHECK (end_date IS NULL OR start_date IS NULL OR end_date > start_date),
    CONSTRAINT ck_competition_season_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_competition_season_updated_at
    BEFORE UPDATE ON competition_season
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_competition_season_competition ON competition_season (competition_id);
CREATE INDEX idx_competition_season_season ON competition_season (season_id);
