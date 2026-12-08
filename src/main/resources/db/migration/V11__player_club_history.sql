-- One spell of a player at a club. The historical backbone of the whole model:
-- every game can derive "which club was player X at in season Y" from this table.
CREATE TABLE player_club_history (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    player_id              BIGINT       NOT NULL REFERENCES player(id) ON DELETE CASCADE,
    club_id                BIGINT       NOT NULL REFERENCES club(id),
    season_id              BIGINT       REFERENCES season(id), -- convenience link for reporting

    start_date             DATE,
    end_date               DATE,   -- NULL = still there / unknown, see is_current
    start_date_confidence  VARCHAR(20)  NOT NULL DEFAULT 'UNKNOWN',
    end_date_confidence    VARCHAR(20)  NOT NULL DEFAULT 'UNKNOWN',

    transfer_type          VARCHAR(20)  NOT NULL,
    shirt_number           SMALLINT,
    appearances            INTEGER,
    goals                  INTEGER,
    assists                INTEGER,
    is_current             BOOLEAN      NOT NULL DEFAULT false,
    notes                  TEXT,

    is_synthetic           BOOLEAN      NOT NULL DEFAULT false,
    data_source_id         BIGINT       NOT NULL REFERENCES data_source(id),
    verification_status    VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED',
    verified_by            VARCHAR(255),
    verified_at            TIMESTAMPTZ,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT ck_pch_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_pch_start_confidence
        CHECK (start_date_confidence IN ('EXACT', 'YEAR_ONLY', 'APPROXIMATE', 'UNKNOWN')),
    CONSTRAINT ck_pch_end_confidence
        CHECK (end_date_confidence IN ('EXACT', 'YEAR_ONLY', 'APPROXIMATE', 'UNKNOWN', 'ONGOING')),
    CONSTRAINT ck_pch_transfer_type
        CHECK (transfer_type IN ('TRANSFER', 'LOAN', 'FREE_AGENT', 'YOUTH', 'UNKNOWN')),
    CONSTRAINT ck_pch_shirt_number CHECK (shirt_number IS NULL OR shirt_number BETWEEN 1 AND 99),
    CONSTRAINT ck_pch_appearances CHECK (appearances IS NULL OR appearances >= 0),
    CONSTRAINT ck_pch_goals CHECK (goals IS NULL OR goals >= 0),
    CONSTRAINT ck_pch_assists CHECK (assists IS NULL OR assists >= 0),
    CONSTRAINT ck_pch_verification_status
        CHECK (verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED')),

    -- A player cannot have two genuinely overlapping club spells at the same time,
    -- except that a LOAN spell is legitimately allowed to overlap the parent-club
    -- registration it originates from - so loans are excluded from this rule.
    -- Rows with no start_date (fully unknown dates) are also excluded, since an
    -- open-ended daterange would otherwise collide with everything.
    CONSTRAINT excl_pch_no_overlapping_spells
        EXCLUDE USING gist (
            player_id WITH =,
            daterange(start_date, COALESCE(end_date, 'infinity'::date), '[]') WITH &&
        ) WHERE (transfer_type <> 'LOAN' AND start_date IS NOT NULL)
);

CREATE TRIGGER trg_player_club_history_updated_at
    BEFORE UPDATE ON player_club_history
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_pch_player ON player_club_history (player_id);
CREATE INDEX idx_pch_club ON player_club_history (club_id);
CREATE INDEX idx_pch_season ON player_club_history (season_id);
CREATE INDEX idx_pch_is_current ON player_club_history (is_current) WHERE is_current = true;
-- "Which players were at club X during season Y" - a core query for all three games.
CREATE INDEX idx_pch_club_season ON player_club_history (club_id, season_id);
