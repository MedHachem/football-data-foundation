-- Match scaffold. Deliberately out of scope for the "~N rows" mock-data counts
-- requested for this phase: neither of the three games needs match-level data
-- yet. The schema exists now so it doesn't require a disruptive migration later,
-- and a handful of rows are seeded in dev purely to prove the schema works.
CREATE TABLE match (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    competition_season_id  BIGINT       NOT NULL REFERENCES competition_season(id),
    home_club_id           BIGINT       NOT NULL REFERENCES club(id),
    away_club_id           BIGINT       NOT NULL REFERENCES club(id),
    match_date             DATE,
    round                  VARCHAR(50),
    venue                  VARCHAR(150),
    home_score             SMALLINT,
    away_score             SMALLINT,
    status                 VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED',

    is_synthetic           BOOLEAN      NOT NULL DEFAULT false,
    data_source_id         BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status    VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by            VARCHAR(255),
    verified_at            TIMESTAMPTZ,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT ck_match_distinct_clubs CHECK (home_club_id <> away_club_id),
    CONSTRAINT ck_match_scores CHECK (
        (home_score IS NULL AND away_score IS NULL)
        OR (home_score >= 0 AND away_score >= 0)
    ),
    CONSTRAINT ck_match_status
        CHECK (status IN ('SCHEDULED', 'PLAYED', 'POSTPONED', 'CANCELLED')),
    CONSTRAINT ck_match_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED')),
    CONSTRAINT uq_match_fixture UNIQUE (competition_season_id, home_club_id, away_club_id, match_date)
);

CREATE TRIGGER trg_match_updated_at
    BEFORE UPDATE ON match
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_match_competition_season ON match (competition_season_id);
CREATE INDEX idx_match_home_club ON match (home_club_id);
CREATE INDEX idx_match_away_club ON match (away_club_id);
CREATE INDEX idx_match_date ON match (match_date);
