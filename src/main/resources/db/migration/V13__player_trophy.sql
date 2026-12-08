-- A trophy or individual award won by a player, always tied to a specific
-- competition edition (even a lifetime individual award is dated to one).
--
-- TEAM_COMPETITION trophies need a "who won it with" context, which is either a
-- club (domestic/continental club competitions) or a country (continental
-- national-team competitions, e.g. AFCON) - mirroring the club_id/country_id
-- split already used on player_competition_participation (V12).
CREATE TABLE player_trophy (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    player_id              BIGINT       NOT NULL REFERENCES player(id) ON DELETE CASCADE,
    competition_season_id  BIGINT       NOT NULL REFERENCES competition_season(id),
    trophy_type            VARCHAR(20)  NOT NULL,
    club_id                BIGINT       REFERENCES club(id),    -- team context for a club competition win
    country_id             BIGINT       REFERENCES country(id), -- team context for a national-team competition win
    award_name             VARCHAR(150), -- e.g. 'Golden Boot', 'Best Player'; required for INDIVIDUAL_AWARD
    awarded_date           DATE,

    is_synthetic           BOOLEAN      NOT NULL DEFAULT false,
    data_source_id         BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status    VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by            VARCHAR(255),
    verified_at            TIMESTAMPTZ,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT ck_trophy_type CHECK (trophy_type IN ('TEAM_COMPETITION', 'INDIVIDUAL_AWARD')),
    CONSTRAINT ck_trophy_team_requires_club_or_country
        CHECK (trophy_type <> 'TEAM_COMPETITION' OR club_id IS NOT NULL OR country_id IS NOT NULL),
    CONSTRAINT ck_trophy_not_both_club_and_country
        CHECK (club_id IS NULL OR country_id IS NULL),
    CONSTRAINT ck_trophy_individual_requires_name
        CHECK (trophy_type <> 'INDIVIDUAL_AWARD' OR award_name IS NOT NULL),
    CONSTRAINT ck_trophy_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE TRIGGER trg_player_trophy_updated_at
    BEFORE UPDATE ON player_trophy
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- De-duplicate: same player can't win the "same" trophy twice in the same
-- edition (coalesce() turns the nullable columns into a comparable value).
CREATE UNIQUE INDEX uq_player_trophy
    ON player_trophy (player_id, competition_season_id, trophy_type,
                       COALESCE(club_id, 0), COALESCE(country_id, 0), COALESCE(award_name, ''));

CREATE INDEX idx_player_trophy_player ON player_trophy (player_id);
CREATE INDEX idx_player_trophy_competition_season ON player_trophy (competition_season_id);
CREATE INDEX idx_player_trophy_club ON player_trophy (club_id);
CREATE INDEX idx_player_trophy_country ON player_trophy (country_id);
