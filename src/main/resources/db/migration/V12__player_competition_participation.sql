-- One player's participation in one edition of a competition, either representing
-- a club (domestic/continental club competitions) or a country (national team
-- competitions, e.g. AFCON). Exactly one of club_id/country_id is set - modelled
-- as two real nullable FKs (not a polymorphic single column) so referential
-- integrity is enforced by Postgres rather than application code.
CREATE TABLE player_competition_participation (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    player_id              BIGINT       NOT NULL REFERENCES player(id) ON DELETE CASCADE,
    competition_season_id  BIGINT       NOT NULL REFERENCES competition_season(id),
    club_id                BIGINT       REFERENCES club(id),
    country_id             BIGINT       REFERENCES country(id),

    appearances            INTEGER,
    goals                  INTEGER,
    assists                INTEGER,
    minutes_played         INTEGER,

    is_synthetic           BOOLEAN      NOT NULL DEFAULT false,
    data_source_id         BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status    VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by            VARCHAR(255),
    verified_at            TIMESTAMPTZ,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT ck_pcp_exactly_one_side CHECK (
        (club_id IS NOT NULL AND country_id IS NULL)
        OR (club_id IS NULL AND country_id IS NOT NULL)
    ),
    CONSTRAINT ck_pcp_appearances CHECK (appearances IS NULL OR appearances >= 0),
    CONSTRAINT ck_pcp_goals CHECK (goals IS NULL OR goals >= 0),
    CONSTRAINT ck_pcp_assists CHECK (assists IS NULL OR assists >= 0),
    CONSTRAINT ck_pcp_minutes CHECK (minutes_played IS NULL OR minutes_played >= 0),
    CONSTRAINT ck_pcp_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_pcp_updated_at
    BEFORE UPDATE ON player_competition_participation
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- One row per player/edition/side - partial unique indexes because club_id and
-- country_id are not both NOT NULL (a plain UNIQUE(a,b,c) would allow duplicate
-- club-side rows as long as country_id kept matching NULL - NULLs are never
-- considered equal in a standard unique constraint).
CREATE UNIQUE INDEX uq_pcp_player_edition_club
    ON player_competition_participation (player_id, competition_season_id, club_id)
    WHERE club_id IS NOT NULL;
CREATE UNIQUE INDEX uq_pcp_player_edition_country
    ON player_competition_participation (player_id, competition_season_id, country_id)
    WHERE country_id IS NOT NULL;

CREATE INDEX idx_pcp_player ON player_competition_participation (player_id);
CREATE INDEX idx_pcp_competition_season ON player_competition_participation (competition_season_id);
CREATE INDEX idx_pcp_club ON player_competition_participation (club_id);
CREATE INDEX idx_pcp_country ON player_competition_participation (country_id);
